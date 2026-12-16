# Ideal English Medium High School ERP — Production Deployment & Security Checklist

## 1. Supabase Database Migrations (Apply in Order)
Run in Supabase SQL Editor or `supabase db push`:
1. `supabase/migrations/001_initial_schema.sql` — 30 normalized tables, constraints, helper functions, and RLS policies.
2. `supabase/migrations/002_phase2_academic_history.sql` — Student academic year promotion history table & RLS.
3. `supabase/migrations/003_phase3_teacher_policies.sql` — Teacher-scoped attendance, homework, marks, and grade scale policies.
4. `supabase/migrations/004_phase4_parent_and_timetable_policies.sql` — Teacher & parent timetable policies.
5. `supabase/migrations/005_phase5_6_fees_and_security.sql` — Sequential receipt generator (`RCPT-IEMHS-YYYY-XXXX`), atomic `record_offline_fee_payment` & `refund_fee_payment` RPCs, and strict pending-only parent online payment RLS.

## 2. Supabase Edge Functions & Server Secrets
Deploy `supabase/functions/verify-payment-gateway/index.ts` and configure secrets strictly on Supabase (never inside the Android app):
- `SUPABASE_SERVICE_ROLE_KEY`
- `PAYMENT_GATEWAY_WEBHOOK_SECRET` (HMAC-SHA256 key from Razorpay / Cashfree / Stripe)
- Optional outbound messaging secrets (for SMS / WhatsApp dispatch functions): provider API token & approved DLT/WhatsApp templates.

## 3. Android Secrets Panel Configuration
In AI Studio Secrets (packaged into `BuildConfig` at build time):
- `SUPABASE_URL=https://<your-project-ref>.supabase.co`
- `SUPABASE_ANON_KEY=<your-supabase-anon-key>`

Never add `SUPABASE_SERVICE_ROLE_KEY` or payment gateway webhook secrets to `.env` or Android source files.

## 4. Security & Google Play Verification Summary
- **Row Level Security**: Enabled on all 30+ PostgreSQL tables; Parents can only read linked children (`is_parent_of_student`), Teachers only assigned sections (`is_teacher_assigned_section`), Management full administrative access (`is_management`).
- **Online Payment Integrity**: Client orders start as `status='pending'` with `signature_verified=false` and cannot be marked `verified` by client-side calls.
- **Scoped Storage**: Photo picker (`PickVisualMedia`), homework document picker (`OpenDocument`), CSV/PDF export (`CreateDocument`), and native A4 printing (`PrintManager`) require zero broad storage permissions.
