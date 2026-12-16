-- ============================================================================
-- IDEAL ENGLISH MEDIUM HIGH SCHOOL ERP - PHASE 3 MIGRATION
-- Teacher Portal RLS refinements for homework submissions review
-- ============================================================================

CREATE POLICY "homework_submissions_teacher_update" ON public.homework_submissions
    FOR UPDATE USING (
        public.is_management()
        OR EXISTS (
            SELECT 1 FROM public.homework h
            WHERE h.id = homework_id
              AND public.is_teacher_assigned_section(h.section_id)
        )
    );
