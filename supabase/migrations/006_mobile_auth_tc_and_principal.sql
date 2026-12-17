-- ============================================================================
-- Migration 006: Mobile (+91) Login Hardening, Student Transfer Certificates
-- (Soft-Archive Protection), Parent Portal Access Restriction, & Principal Name
-- ============================================================================

-- 1. Registered mobile number (+91 default E.164) on profiles
ALTER TABLE public.profiles
    ADD COLUMN IF NOT EXISTS phone TEXT;

CREATE UNIQUE INDEX IF NOT EXISTS idx_profiles_phone_unique
    ON public.profiles (phone)
    WHERE phone IS NOT NULL AND length(trim(phone)) > 0;

-- 2. Configurable Principal Name on school_settings
ALTER TABLE public.school_settings
    ADD COLUMN IF NOT EXISTS principal_name TEXT NOT NULL DEFAULT 'Dr. Ananya Rao';

-- 3. Student lifecycle status (active / transferred / archived)
ALTER TABLE public.students
    ADD COLUMN IF NOT EXISTS status TEXT NOT NULL DEFAULT 'active'
    CHECK (status IN ('active', 'transferred', 'archived'));

UPDATE public.students
SET status = 'archived'
WHERE is_archived = TRUE AND status = 'active';

CREATE INDEX IF NOT EXISTS idx_students_status_active
    ON public.students (status, is_archived, class_id, section_id);

-- 4. Prevent accidental permanent deletion of student records (soft-archive only)
CREATE OR REPLACE FUNCTION public.prevent_student_hard_delete()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'Permanent deletion of student records is prohibited. Use Transfer Certificate (status = transferred) or soft-archive (is_archived = TRUE) to preserve historical attendance, exam, and fee records.';
END;
$$;

DROP TRIGGER IF EXISTS trg_prevent_student_hard_delete ON public.students;
CREATE TRIGGER trg_prevent_student_hard_delete
    BEFORE DELETE ON public.students
    FOR EACH ROW
    EXECUTE FUNCTION public.prevent_student_hard_delete();

-- 5. Transfer Certificates table (strictly Management-authorized)
CREATE TABLE IF NOT EXISTS public.transfer_certificates (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    student_id UUID NOT NULL REFERENCES public.students(id) ON DELETE RESTRICT,
    tc_number TEXT NOT NULL UNIQUE,
    issue_date DATE NOT NULL,
    leaving_date DATE NOT NULL,
    reason_for_leaving TEXT NOT NULL,
    conduct TEXT NOT NULL DEFAULT 'Good',
    remarks TEXT,
    fee_cleared BOOLEAN NOT NULL DEFAULT TRUE,
    principal_name_snapshot TEXT NOT NULL,
    issued_by UUID REFERENCES auth.users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_transfer_certificates_student_id
    ON public.transfer_certificates (student_id);

ALTER TABLE public.transfer_certificates ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "management_full_access_transfer_certificates" ON public.transfer_certificates;
CREATE POLICY "management_full_access_transfer_certificates"
    ON public.transfer_certificates
    FOR ALL
    USING (public.is_management())
    WITH CHECK (public.is_management());

-- 6. Server-side login rate limit tracking table (accessed by auth edge functions)
CREATE TABLE IF NOT EXISTS public.login_rate_limits (
    mobile_e164 TEXT PRIMARY KEY,
    failed_attempts INTEGER NOT NULL DEFAULT 0,
    window_started_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    locked_until TIMESTAMPTZ
);

ALTER TABLE public.login_rate_limits ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "management_read_login_rate_limits" ON public.login_rate_limits;
CREATE POLICY "management_read_login_rate_limits"
    ON public.login_rate_limits
    FOR SELECT
    USING (public.is_management());

-- 7. Restrict Parent Portal RLS access automatically for Transferred/Archived students
CREATE OR REPLACE FUNCTION public.is_parent_of_student(p_student_id UUID)
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT EXISTS (
        SELECT 1
        FROM public.parent_students ps
        JOIN public.parents p ON p.id = ps.parent_id
        JOIN public.students s ON s.id = ps.student_id
        WHERE p.profile_id = auth.uid()
          AND ps.student_id = p_student_id
          AND s.is_archived = FALSE
          AND s.status = 'active'
    );
$$;

-- 8. Atomic RPC to issue Transfer Certificate & soft-archive student while preserving all history
CREATE OR REPLACE FUNCTION public.issue_student_transfer_certificate(
    p_student_id UUID,
    p_tc_number TEXT,
    p_issue_date DATE,
    p_leaving_date DATE,
    p_reason_for_leaving TEXT,
    p_conduct TEXT DEFAULT 'Good',
    p_remarks TEXT DEFAULT NULL
)
RETURNS UUID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_student RECORD;
    v_principal TEXT;
    v_tc_id UUID;
    v_pending_fee NUMERIC := 0;
BEGIN
    IF NOT public.is_management() THEN
        RAISE EXCEPTION 'Only authorized School Management may issue Transfer Certificates.';
    END IF;

    SELECT * INTO v_student
    FROM public.students
    WHERE id = p_student_id
    FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Student record not found.';
    END IF;

    IF v_student.status = 'transferred' THEN
        RAISE EXCEPTION 'Transfer Certificate has already been issued for this student.';
    END IF;

    SELECT COALESCE(NULLIF(trim(principal_name), ''), 'Dr. Ananya Rao')
    INTO v_principal
    FROM public.school_settings
    LIMIT 1;

    SELECT COALESCE(SUM(GREATEST(total_fee_inr - discount_inr - paid_inr, 0)), 0)
    INTO v_pending_fee
    FROM public.student_fee_accounts
    WHERE student_id = p_student_id;

    INSERT INTO public.transfer_certificates (
        student_id,
        tc_number,
        issue_date,
        leaving_date,
        reason_for_leaving,
        conduct,
        remarks,
        fee_cleared,
        principal_name_snapshot,
        issued_by
    ) VALUES (
        p_student_id,
        trim(p_tc_number),
        p_issue_date,
        p_leaving_date,
        trim(p_reason_for_leaving),
        COALESCE(NULLIF(trim(p_conduct), ''), 'Good'),
        NULLIF(trim(COALESCE(p_remarks, '')), ''),
        (v_pending_fee <= 0.01),
        COALESCE(v_principal, 'Dr. Ananya Rao'),
        auth.uid()
    )
    RETURNING id INTO v_tc_id;

    UPDATE public.students
    SET status = 'transferred',
        is_archived = TRUE,
        updated_at = NOW()
    WHERE id = p_student_id;

    INSERT INTO public.student_academic_records (
        student_id,
        academic_year_id,
        class_id,
        section_id,
        status,
        remarks
    ) VALUES (
        p_student_id,
        v_student.academic_year_id,
        v_student.class_id,
        v_student.section_id,
        'transferred',
        'TC ' || trim(p_tc_number) || ' issued (' || p_leaving_date::TEXT || ') - ' || trim(p_reason_for_leaving)
    );

    INSERT INTO public.audit_logs (actor_id, action, entity_type, entity_id)
    VALUES (auth.uid(), 'STUDENT_TRANSFERRED_TC_ISSUED', 'transfer_certificates', v_tc_id);

    RETURN v_tc_id;
END;
$$;
