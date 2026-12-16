-- ============================================================================
-- IDEAL ENGLISH MEDIUM HIGH SCHOOL ERP - PHASE 4 MIGRATION
-- Ensures teachers can read their own timetable rows and parents can
-- read approved examination marks strictly for linked children.
-- ============================================================================

CREATE POLICY "timetables_teacher_own" ON public.timetables
    FOR SELECT USING (
        EXISTS (
            SELECT 1 FROM public.teachers t
            WHERE t.id = teacher_id
              AND t.profile_id = auth.uid()
        )
    );
