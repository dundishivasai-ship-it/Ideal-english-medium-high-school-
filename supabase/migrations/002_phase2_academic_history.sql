-- ============================================================================
-- IDEAL ENGLISH MEDIUM HIGH SCHOOL ERP - PHASE 2 MIGRATION
-- Adds student_academic_records to preserve academic history across promotions
-- ============================================================================

CREATE TABLE IF NOT EXISTS public.student_academic_records (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    student_id UUID NOT NULL REFERENCES public.students(id) ON DELETE CASCADE,
    academic_year_id UUID NOT NULL REFERENCES public.academic_years(id) ON DELETE RESTRICT,
    class_id UUID NOT NULL REFERENCES public.classes(id) ON DELETE RESTRICT,
    section_id UUID NOT NULL REFERENCES public.sections(id) ON DELETE RESTRICT,
    status TEXT NOT NULL DEFAULT 'enrolled'
        CHECK (status IN ('enrolled', 'promoted', 'retained', 'graduated', 'transferred')),
    remarks TEXT,
    recorded_by UUID REFERENCES public.profiles(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (student_id, academic_year_id)
);

CREATE INDEX idx_student_academic_records_student
    ON public.student_academic_records(student_id);
CREATE INDEX idx_student_academic_records_year
    ON public.student_academic_records(academic_year_id);

CREATE TRIGGER trg_student_academic_records_updated_at
    BEFORE UPDATE ON public.student_academic_records
    FOR EACH ROW EXECUTE FUNCTION public.set_updated_at();

ALTER TABLE public.student_academic_records ENABLE ROW LEVEL SECURITY;

CREATE POLICY "student_academic_records_select" ON public.student_academic_records
    FOR SELECT USING (
        public.is_management()
        OR public.is_teacher_assigned_section(section_id)
        OR public.is_parent_of_student(student_id)
    );

CREATE POLICY "student_academic_records_manage" ON public.student_academic_records
    FOR ALL USING (public.is_management()) WITH CHECK (public.is_management());
