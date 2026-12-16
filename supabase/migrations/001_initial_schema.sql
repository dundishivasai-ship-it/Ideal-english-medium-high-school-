-- ============================================================================
-- IDEAL ENGLISH MEDIUM HIGH SCHOOL ERP - PHASE 1 DATABASE SCHEMA & RLS
-- Target: PostgreSQL 15+ (Supabase)
-- Notes:
--   - All 30 normalized core tables with PKs, FKs, constraints, indexes,
--     timestamps, and strict Row Level Security (RLS) policies.
--   - Do NOT invent school-specific fee amounts, dates, or grading rules here;
--     management configures those via school_settings / academic_years / fees.
-- ============================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- ----------------------------------------------------------------------------
-- Trigger for automatic updated_at timestamps
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.set_updated_at()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$;

-- ----------------------------------------------------------------------------
-- 1. profiles (1:1 with auth.users)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    full_name TEXT NOT NULL CHECK (char_length(trim(full_name)) > 0),
    email TEXT UNIQUE,
    phone TEXT,
    avatar_url TEXT,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TRIGGER trg_profiles_updated_at
    BEFORE UPDATE ON public.profiles
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 2. user_roles (Strict RBAC: management, teacher, parent)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.user_roles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    role TEXT NOT NULL CHECK (role IN ('management', 'teacher', 'parent')),
    granted_by UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, role)
);

CREATE INDEX idx_user_roles_user_id ON public.user_roles(user_id);

CREATE TRIGGER trg_user_roles_updated_at
    BEFORE UPDATE ON public.user_roles
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 3. school_settings
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.school_settings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    school_name TEXT NOT NULL DEFAULT 'Ideal English Medium High School',
    medium TEXT NOT NULL DEFAULT 'English',
    currency_code TEXT NOT NULL DEFAULT 'INR',
    currency_symbol TEXT NOT NULL DEFAULT '₹',
    address TEXT,
    phone TEXT,
    email TEXT,
    logo_url TEXT,
    grade_scale_config JSONB NOT NULL DEFAULT '[]'::JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TRIGGER trg_school_settings_updated_at
    BEFORE UPDATE ON public.school_settings
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 4. academic_years
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.academic_years (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name TEXT NOT NULL UNIQUE, -- Configurable by management (e.g. "2026-2027")
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (end_date > start_date)
);

CREATE UNIQUE INDEX idx_academic_years_single_active
    ON public.academic_years (is_active) WHERE is_active = TRUE;

CREATE TRIGGER trg_academic_years_updated_at
    BEFORE UPDATE ON public.academic_years
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 5. classes (Nursery, LKG, UKG, 1st to 10th)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.classes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name TEXT NOT NULL UNIQUE,
    display_order INTEGER NOT NULL UNIQUE CHECK (display_order >= 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TRIGGER trg_classes_updated_at
    BEFORE UPDATE ON public.classes
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 6. sections
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.sections (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    class_id UUID NOT NULL REFERENCES public.classes(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    capacity INTEGER CHECK (capacity IS NULL OR capacity > 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (class_id, name)
);

CREATE INDEX idx_sections_class_id ON public.sections(class_id);

CREATE TRIGGER trg_sections_updated_at
    BEFORE UPDATE ON public.sections
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 7. subjects
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.subjects (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code TEXT NOT NULL UNIQUE,
    name TEXT NOT NULL,
    description TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TRIGGER trg_subjects_updated_at
    BEFORE UPDATE ON public.subjects
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 8. teachers
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.teachers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    profile_id UUID UNIQUE REFERENCES public.profiles(id) ON DELETE SET NULL,
    teacher_code TEXT NOT NULL UNIQUE,
    full_name TEXT NOT NULL,
    contact_number TEXT NOT NULL,
    email TEXT NOT NULL UNIQUE,
    address TEXT,
    qualification TEXT,
    joining_date DATE NOT NULL,
    account_status TEXT NOT NULL DEFAULT 'active' CHECK (account_status IN ('active', 'inactive', 'on_leave')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_teachers_profile_id ON public.teachers(profile_id);

CREATE TRIGGER trg_teachers_updated_at
    BEFORE UPDATE ON public.teachers
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 9. teacher_assignments
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.teacher_assignments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    teacher_id UUID NOT NULL REFERENCES public.teachers(id) ON DELETE CASCADE,
    academic_year_id UUID NOT NULL REFERENCES public.academic_years(id) ON DELETE CASCADE,
    class_id UUID NOT NULL REFERENCES public.classes(id) ON DELETE CASCADE,
    section_id UUID NOT NULL REFERENCES public.sections(id) ON DELETE CASCADE,
    subject_id UUID NOT NULL REFERENCES public.subjects(id) ON DELETE CASCADE,
    is_class_teacher BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (teacher_id, academic_year_id, section_id, subject_id)
);

CREATE INDEX idx_teacher_assignments_teacher ON public.teacher_assignments(teacher_id);
CREATE INDEX idx_teacher_assignments_section ON public.teacher_assignments(section_id);

CREATE TRIGGER trg_teacher_assignments_updated_at
    BEFORE UPDATE ON public.teacher_assignments
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 10. parents
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.parents (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    profile_id UUID UNIQUE REFERENCES public.profiles(id) ON DELETE SET NULL,
    full_name TEXT NOT NULL,
    mobile_number TEXT NOT NULL,
    email TEXT,
    address TEXT,
    emergency_contact TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_parents_profile_id ON public.parents(profile_id);

CREATE TRIGGER trg_parents_updated_at
    BEFORE UPDATE ON public.parents
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 11. students
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.students (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    admission_number TEXT NOT NULL UNIQUE,
    full_name TEXT NOT NULL,
    date_of_birth DATE NOT NULL,
    gender TEXT NOT NULL CHECK (gender IN ('male', 'female', 'other')),
    class_id UUID NOT NULL REFERENCES public.classes(id) ON DELETE RESTRICT,
    section_id UUID NOT NULL REFERENCES public.sections(id) ON DELETE RESTRICT,
    academic_year_id UUID NOT NULL REFERENCES public.academic_years(id) ON DELETE RESTRICT,
    admission_date DATE NOT NULL,
    photo_url TEXT,
    address TEXT NOT NULL,
    emergency_contact TEXT NOT NULL,
    previous_school TEXT,
    is_archived BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_students_class_section ON public.students(class_id, section_id);
CREATE INDEX idx_students_academic_year ON public.students(academic_year_id);

CREATE TRIGGER trg_students_updated_at
    BEFORE UPDATE ON public.students
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 12. parent_students (Many-to-Many link for strict Parent-Child RLS)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.parent_students (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    parent_id UUID NOT NULL REFERENCES public.parents(id) ON DELETE CASCADE,
    student_id UUID NOT NULL REFERENCES public.students(id) ON DELETE CASCADE,
    relationship TEXT NOT NULL DEFAULT 'guardian' CHECK (relationship IN ('father', 'mother', 'guardian')),
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (parent_id, student_id)
);

CREATE INDEX idx_parent_students_parent ON public.parent_students(parent_id);
CREATE INDEX idx_parent_students_student ON public.parent_students(student_id);

-- ----------------------------------------------------------------------------
-- 13. attendance
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.attendance (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    student_id UUID NOT NULL REFERENCES public.students(id) ON DELETE CASCADE,
    section_id UUID NOT NULL REFERENCES public.sections(id) ON DELETE RESTRICT,
    academic_year_id UUID NOT NULL REFERENCES public.academic_years(id) ON DELETE RESTRICT,
    attendance_date DATE NOT NULL,
    status TEXT NOT NULL CHECK (status IN ('present', 'absent', 'late', 'leave')),
    marked_by UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    remarks TEXT,
    correction_history JSONB NOT NULL DEFAULT '[]'::JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (student_id, attendance_date)
);

CREATE INDEX idx_attendance_date_section ON public.attendance(attendance_date, section_id);

CREATE TRIGGER trg_attendance_updated_at
    BEFORE UPDATE ON public.attendance
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 14. homework
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.homework (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    teacher_id UUID NOT NULL REFERENCES public.teachers(id) ON DELETE CASCADE,
    academic_year_id UUID NOT NULL REFERENCES public.academic_years(id) ON DELETE CASCADE,
    class_id UUID NOT NULL REFERENCES public.classes(id) ON DELETE CASCADE,
    section_id UUID NOT NULL REFERENCES public.sections(id) ON DELETE CASCADE,
    subject_id UUID NOT NULL REFERENCES public.subjects(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    description TEXT NOT NULL,
    due_date DATE NOT NULL,
    attachment_url TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_homework_section_due ON public.homework(section_id, due_date);

CREATE TRIGGER trg_homework_updated_at
    BEFORE UPDATE ON public.homework
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 15. homework_submissions
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.homework_submissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    homework_id UUID NOT NULL REFERENCES public.homework(id) ON DELETE CASCADE,
    student_id UUID NOT NULL REFERENCES public.students(id) ON DELETE CASCADE,
    submission_status TEXT NOT NULL DEFAULT 'pending' CHECK (submission_status IN ('pending', 'submitted', 'reviewed')),
    attachment_url TEXT,
    teacher_remarks TEXT,
    submitted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (homework_id, student_id)
);

CREATE TRIGGER trg_homework_submissions_updated_at
    BEFORE UPDATE ON public.homework_submissions
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 16. examinations
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.examinations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    academic_year_id UUID NOT NULL REFERENCES public.academic_years(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    is_result_approved BOOLEAN NOT NULL DEFAULT FALSE,
    approved_by UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (end_date >= start_date)
);

CREATE TRIGGER trg_examinations_updated_at
    BEFORE UPDATE ON public.examinations
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 17. exam_subjects
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.exam_subjects (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    examination_id UUID NOT NULL REFERENCES public.examinations(id) ON DELETE CASCADE,
    class_id UUID NOT NULL REFERENCES public.classes(id) ON DELETE CASCADE,
    subject_id UUID NOT NULL REFERENCES public.subjects(id) ON DELETE CASCADE,
    exam_date DATE,
    max_marks NUMERIC(6,2) NOT NULL CHECK (max_marks > 0),
    passing_marks NUMERIC(6,2) NOT NULL CHECK (passing_marks >= 0 AND passing_marks <= max_marks),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (examination_id, class_id, subject_id)
);

CREATE TRIGGER trg_exam_subjects_updated_at
    BEFORE UPDATE ON public.exam_subjects
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 18. marks
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.marks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    exam_subject_id UUID NOT NULL REFERENCES public.exam_subjects(id) ON DELETE CASCADE,
    student_id UUID NOT NULL REFERENCES public.students(id) ON DELETE CASCADE,
    obtained_marks NUMERIC(6,2) CHECK (obtained_marks IS NULL OR obtained_marks >= 0),
    is_absent BOOLEAN NOT NULL DEFAULT FALSE,
    grade TEXT,
    remarks TEXT,
    entered_by UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (exam_subject_id, student_id)
);

CREATE TRIGGER trg_marks_updated_at
    BEFORE UPDATE ON public.marks
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 19. timetables
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.timetables (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    academic_year_id UUID NOT NULL REFERENCES public.academic_years(id) ON DELETE CASCADE,
    class_id UUID NOT NULL REFERENCES public.classes(id) ON DELETE CASCADE,
    section_id UUID NOT NULL REFERENCES public.sections(id) ON DELETE CASCADE,
    subject_id UUID NOT NULL REFERENCES public.subjects(id) ON DELETE RESTRICT,
    teacher_id UUID NOT NULL REFERENCES public.teachers(id) ON DELETE RESTRICT,
    day_of_week SMALLINT NOT NULL CHECK (day_of_week BETWEEN 1 AND 6),
    period_number SMALLINT NOT NULL CHECK (period_number > 0),
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (end_time > start_time),
    UNIQUE (academic_year_id, section_id, day_of_week, period_number),
    UNIQUE (academic_year_id, teacher_id, day_of_week, period_number)
);

CREATE TRIGGER trg_timetables_updated_at
    BEFORE UPDATE ON public.timetables
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 20. fee_categories
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.fee_categories (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name TEXT NOT NULL UNIQUE,
    description TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TRIGGER trg_fee_categories_updated_at
    BEFORE UPDATE ON public.fee_categories
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 21. fee_structures
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.fee_structures (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    academic_year_id UUID NOT NULL REFERENCES public.academic_years(id) ON DELETE CASCADE,
    class_id UUID NOT NULL REFERENCES public.classes(id) ON DELETE CASCADE,
    fee_category_id UUID NOT NULL REFERENCES public.fee_categories(id) ON DELETE RESTRICT,
    amount_inr NUMERIC(12,2) NOT NULL CHECK (amount_inr >= 0),
    due_date DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (academic_year_id, class_id, fee_category_id)
);

CREATE TRIGGER trg_fee_structures_updated_at
    BEFORE UPDATE ON public.fee_structures
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 22. student_fee_accounts
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.student_fee_accounts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    student_id UUID NOT NULL REFERENCES public.students(id) ON DELETE CASCADE,
    academic_year_id UUID NOT NULL REFERENCES public.academic_years(id) ON DELETE CASCADE,
    total_fee_inr NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (total_fee_inr >= 0),
    discount_inr NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (discount_inr >= 0),
    paid_inr NUMERIC(12,2) NOT NULL DEFAULT 0 CHECK (paid_inr >= 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (student_id, academic_year_id)
);

CREATE TRIGGER trg_student_fee_accounts_updated_at
    BEFORE UPDATE ON public.student_fee_accounts
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 23. payments
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.payments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    student_fee_account_id UUID NOT NULL REFERENCES public.student_fee_accounts(id) ON DELETE RESTRICT,
    student_id UUID NOT NULL REFERENCES public.students(id) ON DELETE RESTRICT,
    amount_inr NUMERIC(12,2) NOT NULL CHECK (amount_inr > 0),
    payment_method TEXT NOT NULL CHECK (payment_method IN ('cash', 'upi', 'card', 'net_banking')),
    payment_mode TEXT NOT NULL CHECK (payment_mode IN ('offline', 'online')),
    status TEXT NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'verified', 'failed', 'refunded')),
    recorded_by UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    paid_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_payments_student ON public.payments(student_id);

CREATE TRIGGER trg_payments_updated_at
    BEFORE UPDATE ON public.payments
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 24. payment_gateway_transactions (Verified server-side only)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.payment_gateway_transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    payment_id UUID NOT NULL UNIQUE REFERENCES public.payments(id) ON DELETE CASCADE,
    provider TEXT NOT NULL,
    gateway_order_id TEXT NOT NULL UNIQUE,
    gateway_payment_id TEXT UNIQUE,
    signature_verified BOOLEAN NOT NULL DEFAULT FALSE,
    raw_status TEXT NOT NULL,
    verified_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TRIGGER trg_pgt_updated_at
    BEFORE UPDATE ON public.payment_gateway_transactions
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 25. receipts
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.receipts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    payment_id UUID NOT NULL UNIQUE REFERENCES public.payments(id) ON DELETE RESTRICT,
    receipt_number TEXT NOT NULL UNIQUE,
    issued_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    pdf_storage_path TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ----------------------------------------------------------------------------
-- 26. announcements
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.announcements (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    title TEXT NOT NULL,
    body TEXT NOT NULL,
    target_role TEXT NOT NULL DEFAULT 'all' CHECK (target_role IN ('all', 'management', 'teacher', 'parent')),
    published_by UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    published_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TRIGGER trg_announcements_updated_at
    BEFORE UPDATE ON public.announcements
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 27. notifications
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    recipient_user_id UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    event_type TEXT NOT NULL CHECK (event_type IN ('attendance', 'homework', 'exam_result', 'fee_receipt', 'fee_reminder', 'announcement')),
    title TEXT NOT NULL,
    message TEXT NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_notifications_recipient ON public.notifications(recipient_user_id, is_read);

-- ----------------------------------------------------------------------------
-- 28. notification_preferences
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.notification_preferences (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL UNIQUE REFERENCES public.profiles(id) ON DELETE CASCADE,
    in_app_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    sms_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    whatsapp_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    parental_consent_granted BOOLEAN NOT NULL DEFAULT FALSE,
    consent_updated_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TRIGGER trg_notification_preferences_updated_at
    BEFORE UPDATE ON public.notification_preferences
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 29. notification_delivery_logs
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.notification_delivery_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    notification_id UUID REFERENCES public.notifications(id) ON DELETE SET NULL,
    channel TEXT NOT NULL CHECK (channel IN ('in_app', 'sms', 'whatsapp')),
    provider_message_id TEXT,
    delivery_status TEXT NOT NULL CHECK (delivery_status IN ('queued', 'sent', 'delivered', 'failed')),
    error_message TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ----------------------------------------------------------------------------
-- 30. audit_logs
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_user_id UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    action TEXT NOT NULL,
    entity_type TEXT NOT NULL,
    entity_id UUID,
    details JSONB NOT NULL DEFAULT '{}'::JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_logs_actor_created ON public.audit_logs(actor_user_id, created_at DESC);

-- ============================================================================
-- SECURITY HELPER FUNCTIONS FOR ROW LEVEL SECURITY (RLS)
-- ============================================================================

CREATE OR REPLACE FUNCTION public.has_role(required_role TEXT)
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT EXISTS (
        SELECT 1
        FROM public.user_roles ur
        WHERE ur.user_id = auth.uid()
          AND ur.role = required_role
    );
$$;

CREATE OR REPLACE FUNCTION public.is_management()
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT public.has_role('management');
$$;

CREATE OR REPLACE FUNCTION public.is_teacher_assigned_section(target_section_id UUID)
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT EXISTS (
        SELECT 1
        FROM public.teacher_assignments ta
        JOIN public.teachers t ON t.id = ta.teacher_id
        WHERE t.profile_id = auth.uid()
          AND ta.section_id = target_section_id
    );
$$;

CREATE OR REPLACE FUNCTION public.is_parent_of_student(target_student_id UUID)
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
        WHERE p.profile_id = auth.uid()
          AND ps.student_id = target_student_id
    );
$$;

-- ============================================================================
-- ENABLE ROW LEVEL SECURITY ON ALL 30 TABLES
-- ============================================================================
ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_roles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.school_settings ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.academic_years ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.classes ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.sections ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.subjects ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.teachers ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.teacher_assignments ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.parents ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.students ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.parent_students ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.attendance ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.homework ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.homework_submissions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.examinations ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.exam_subjects ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.marks ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.timetables ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.fee_categories ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.fee_structures ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.student_fee_accounts ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.payments ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.payment_gateway_transactions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.receipts ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.announcements ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.notifications ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.notification_preferences ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.notification_delivery_logs ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.audit_logs ENABLE ROW LEVEL SECURITY;

-- ============================================================================
-- RLS POLICIES
-- ============================================================================

-- profiles: users read/update own profile; management reads all
CREATE POLICY "profiles_select_own_or_management" ON public.profiles
    FOR SELECT USING (id = auth.uid() OR public.is_management());
CREATE POLICY "profiles_update_own_or_management" ON public.profiles
    FOR UPDATE USING (id = auth.uid() OR public.is_management());
CREATE POLICY "profiles_insert_management" ON public.profiles
    FOR INSERT WITH CHECK (public.is_management());

-- user_roles: users read own role; only management manages roles
CREATE POLICY "user_roles_select_own_or_management" ON public.user_roles
    FOR SELECT USING (user_id = auth.uid() OR public.is_management());
CREATE POLICY "user_roles_manage" ON public.user_roles
    FOR ALL USING (public.is_management()) WITH CHECK (public.is_management());

-- school_settings, academic_years, classes, sections, subjects, fee_categories:
-- Authenticated school users can read; only management can modify
CREATE POLICY "school_settings_read" ON public.school_settings FOR SELECT USING (auth.uid() IS NOT NULL);
CREATE POLICY "school_settings_write" ON public.school_settings FOR ALL USING (public.is_management()) WITH CHECK (public.is_management());

CREATE POLICY "academic_years_read" ON public.academic_years FOR SELECT USING (auth.uid() IS NOT NULL);
CREATE POLICY "academic_years_write" ON public.academic_years FOR ALL USING (public.is_management()) WITH CHECK (public.is_management());

CREATE POLICY "classes_read" ON public.classes FOR SELECT USING (auth.uid() IS NOT NULL);
CREATE POLICY "classes_write" ON public.classes FOR ALL USING (public.is_management()) WITH CHECK (public.is_management());

CREATE POLICY "sections_read" ON public.sections FOR SELECT USING (auth.uid() IS NOT NULL);
CREATE POLICY "sections_write" ON public.sections FOR ALL USING (public.is_management()) WITH CHECK (public.is_management());

CREATE POLICY "subjects_read" ON public.subjects FOR SELECT USING (auth.uid() IS NOT NULL);
CREATE POLICY "subjects_write" ON public.subjects FOR ALL USING (public.is_management()) WITH CHECK (public.is_management());

CREATE POLICY "fee_categories_read" ON public.fee_categories FOR SELECT USING (auth.uid() IS NOT NULL);
CREATE POLICY "fee_categories_write" ON public.fee_categories FOR ALL USING (public.is_management()) WITH CHECK (public.is_management());

-- teachers & teacher_assignments
CREATE POLICY "teachers_select" ON public.teachers
    FOR SELECT USING (public.is_management() OR profile_id = auth.uid());
CREATE POLICY "teachers_manage" ON public.teachers
    FOR ALL USING (public.is_management()) WITH CHECK (public.is_management());

CREATE POLICY "teacher_assignments_select" ON public.teacher_assignments
    FOR SELECT USING (
        public.is_management()
        OR EXISTS (SELECT 1 FROM public.teachers t WHERE t.id = teacher_id AND t.profile_id = auth.uid())
    );
CREATE POLICY "teacher_assignments_manage" ON public.teacher_assignments
    FOR ALL USING (public.is_management()) WITH CHECK (public.is_management());

-- parents & parent_students
CREATE POLICY "parents_select" ON public.parents
    FOR SELECT USING (public.is_management() OR profile_id = auth.uid());
CREATE POLICY "parents_manage" ON public.parents
    FOR ALL USING (public.is_management()) WITH CHECK (public.is_management());

CREATE POLICY "parent_students_select" ON public.parent_students
    FOR SELECT USING (
        public.is_management()
        OR EXISTS (SELECT 1 FROM public.parents p WHERE p.id = parent_id AND p.profile_id = auth.uid())
    );
CREATE POLICY "parent_students_manage" ON public.parent_students
    FOR ALL USING (public.is_management()) WITH CHECK (public.is_management());

-- students: management all, assigned teachers only their sections, parents only linked children
CREATE POLICY "students_select" ON public.students
    FOR SELECT USING (
        public.is_management()
        OR public.is_teacher_assigned_section(section_id)
        OR public.is_parent_of_student(id)
    );
CREATE POLICY "students_manage" ON public.students
    FOR ALL USING (public.is_management()) WITH CHECK (public.is_management());

-- attendance: management all, assigned teachers read/insert/update for assigned sections, parents read linked children
CREATE POLICY "attendance_select" ON public.attendance
    FOR SELECT USING (
        public.is_management()
        OR public.is_teacher_assigned_section(section_id)
        OR public.is_parent_of_student(student_id)
    );
CREATE POLICY "attendance_teacher_write" ON public.attendance
    FOR INSERT WITH CHECK (public.is_management() OR public.is_teacher_assigned_section(section_id));
CREATE POLICY "attendance_teacher_update" ON public.attendance
    FOR UPDATE USING (public.is_management() OR public.is_teacher_assigned_section(section_id));

-- homework & submissions
CREATE POLICY "homework_select" ON public.homework
    FOR SELECT USING (
        public.is_management()
        OR public.is_teacher_assigned_section(section_id)
        OR EXISTS (
            SELECT 1 FROM public.students s
            WHERE s.section_id = homework.section_id
              AND public.is_parent_of_student(s.id)
        )
    );
CREATE POLICY "homework_teacher_manage" ON public.homework
    FOR ALL USING (
        public.is_management()
        OR EXISTS (SELECT 1 FROM public.teachers t WHERE t.id = teacher_id AND t.profile_id = auth.uid())
    ) WITH CHECK (
        public.is_management()
        OR (
            public.is_teacher_assigned_section(section_id)
            AND EXISTS (SELECT 1 FROM public.teachers t WHERE t.id = teacher_id AND t.profile_id = auth.uid())
        )
    );

CREATE POLICY "homework_submissions_select" ON public.homework_submissions
    FOR SELECT USING (
        public.is_management()
        OR public.is_parent_of_student(student_id)
        OR EXISTS (
            SELECT 1 FROM public.homework h
            WHERE h.id = homework_id AND public.is_teacher_assigned_section(h.section_id)
        )
    );

-- examinations, exam_subjects, marks
CREATE POLICY "examinations_read" ON public.examinations FOR SELECT USING (auth.uid() IS NOT NULL);
CREATE POLICY "examinations_manage" ON public.examinations FOR ALL USING (public.is_management()) WITH CHECK (public.is_management());

CREATE POLICY "exam_subjects_read" ON public.exam_subjects FOR SELECT USING (auth.uid() IS NOT NULL);
CREATE POLICY "exam_subjects_manage" ON public.exam_subjects FOR ALL USING (public.is_management()) WITH CHECK (public.is_management());

CREATE POLICY "marks_select" ON public.marks
    FOR SELECT USING (
        public.is_management()
        OR public.is_parent_of_student(student_id)
        OR EXISTS (
            SELECT 1 FROM public.students s
            WHERE s.id = student_id AND public.is_teacher_assigned_section(s.section_id)
        )
    );
CREATE POLICY "marks_write" ON public.marks
    FOR ALL USING (
        public.is_management()
        OR EXISTS (
            SELECT 1 FROM public.students s
            WHERE s.id = student_id AND public.is_teacher_assigned_section(s.section_id)
        )
    );

-- timetables
CREATE POLICY "timetables_select" ON public.timetables
    FOR SELECT USING (
        public.is_management()
        OR public.is_teacher_assigned_section(section_id)
        OR EXISTS (
            SELECT 1 FROM public.students s
            WHERE s.section_id = timetables.section_id AND public.is_parent_of_student(s.id)
        )
    );
CREATE POLICY "timetables_manage" ON public.timetables FOR ALL USING (public.is_management()) WITH CHECK (public.is_management());

-- fees, payments, receipts (Parents only read their children; only management/server writes verified payments)
CREATE POLICY "fee_structures_read" ON public.fee_structures FOR SELECT USING (auth.uid() IS NOT NULL);
CREATE POLICY "fee_structures_manage" ON public.fee_structures FOR ALL USING (public.is_management()) WITH CHECK (public.is_management());

CREATE POLICY "student_fee_accounts_select" ON public.student_fee_accounts
    FOR SELECT USING (public.is_management() OR public.is_parent_of_student(student_id));
CREATE POLICY "student_fee_accounts_manage" ON public.student_fee_accounts
    FOR ALL USING (public.is_management()) WITH CHECK (public.is_management());

CREATE POLICY "payments_select" ON public.payments
    FOR SELECT USING (public.is_management() OR public.is_parent_of_student(student_id));
CREATE POLICY "payments_manage" ON public.payments
    FOR ALL USING (public.is_management()) WITH CHECK (public.is_management());

CREATE POLICY "payment_gateway_tx_select" ON public.payment_gateway_transactions
    FOR SELECT USING (
        public.is_management()
        OR EXISTS (SELECT 1 FROM public.payments p WHERE p.id = payment_id AND public.is_parent_of_student(p.student_id))
    );

CREATE POLICY "receipts_select" ON public.receipts
    FOR SELECT USING (
        public.is_management()
        OR EXISTS (SELECT 1 FROM public.payments p WHERE p.id = payment_id AND public.is_parent_of_student(p.student_id))
    );
CREATE POLICY "receipts_manage" ON public.receipts FOR ALL USING (public.is_management()) WITH CHECK (public.is_management());

-- announcements, notifications, preferences, logs, audit
CREATE POLICY "announcements_read" ON public.announcements
    FOR SELECT USING (
        auth.uid() IS NOT NULL
        AND (target_role = 'all' OR public.has_role(target_role) OR public.is_management())
    );
CREATE POLICY "announcements_manage" ON public.announcements FOR ALL USING (public.is_management()) WITH CHECK (public.is_management());

CREATE POLICY "notifications_select_own" ON public.notifications
    FOR SELECT USING (recipient_user_id = auth.uid() OR public.is_management());
CREATE POLICY "notifications_update_own" ON public.notifications
    FOR UPDATE USING (recipient_user_id = auth.uid());

CREATE POLICY "notification_preferences_own" ON public.notification_preferences
    FOR ALL USING (user_id = auth.uid() OR public.is_management()) WITH CHECK (user_id = auth.uid() OR public.is_management());

CREATE POLICY "notification_delivery_logs_management" ON public.notification_delivery_logs
    FOR SELECT USING (public.is_management());

CREATE POLICY "audit_logs_management" ON public.audit_logs
    FOR SELECT USING (public.is_management());
CREATE POLICY "audit_logs_insert_authenticated" ON public.audit_logs
    FOR INSERT WITH CHECK (auth.uid() IS NOT NULL AND actor_user_id = auth.uid());
