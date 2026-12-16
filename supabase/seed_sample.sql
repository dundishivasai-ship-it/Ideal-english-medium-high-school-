-- ============================================================================
-- SYNTHETIC SAMPLE DATA FOR DEVELOPMENT TESTING ONLY
-- Do NOT insert real student, teacher, or parent PII here.
-- ============================================================================

INSERT INTO public.school_settings (school_name, medium, currency_code, currency_symbol)
VALUES ('Ideal English Medium High School', 'English', 'INR', '₹')
ON CONFLICT DO NOTHING;

INSERT INTO public.classes (name, display_order) VALUES
    ('Nursery', 0),
    ('LKG', 1),
    ('UKG', 2),
    ('1st', 3),
    ('2nd', 4),
    ('3rd', 5),
    ('4th', 6),
    ('5th', 7),
    ('6th', 8),
    ('7th', 9),
    ('8th', 10),
    ('9th', 11),
    ('10th', 12)
ON CONFLICT (name) DO NOTHING;

-- Sections A & B for classes can be created by management or seeded for testing:
INSERT INTO public.sections (class_id, name, capacity)
SELECT c.id, s.sec_name, 40
FROM public.classes c
CROSS JOIN (VALUES ('A'), ('B')) AS s(sec_name)
ON CONFLICT (class_id, name) DO NOTHING;
