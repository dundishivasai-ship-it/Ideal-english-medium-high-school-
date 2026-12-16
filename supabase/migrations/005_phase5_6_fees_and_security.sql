-- ============================================================================
-- IDEAL ENGLISH MEDIUM HIGH SCHOOL ERP - PHASE 5 & 6 MIGRATION
-- Fee Management (INR), Atomic Payment & Receipt RPCs, Server-Verified
-- Online Gateway Constraints, Timetable & Admin Security Audit Enhancements
-- ============================================================================

-- 1. Unique sequential receipt number helper (e.g., RCPT-IEMHS-2026-0001)
CREATE SEQUENCE IF NOT EXISTS public.fee_receipt_seq START 1;

CREATE OR REPLACE FUNCTION public.generate_receipt_number()
RETURNS TEXT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    seq_val BIGINT;
    yr TEXT;
BEGIN
    seq_val := nextval('public.fee_receipt_seq');
    yr := to_char(CURRENT_DATE, 'YYYY');
    RETURN 'RCPT-IEMHS-' || yr || '-' || lpad(seq_val::TEXT, 4, '0');
END;
$$;

-- 2. Allow parents to initiate ONLY 'pending' online payments for linked children.
--    They can NEVER mark a payment 'verified' or alter student_fee_accounts.
DROP POLICY IF EXISTS "payments_parent_insert_pending" ON public.payments;
CREATE POLICY "payments_parent_insert_pending" ON public.payments
    FOR INSERT
    WITH CHECK (
        public.is_parent_of_student(student_id)
        AND payment_mode = 'online'
        AND status = 'pending'
    );

DROP POLICY IF EXISTS "payment_gateway_tx_parent_insert" ON public.payment_gateway_transactions;
CREATE POLICY "payment_gateway_tx_parent_insert" ON public.payment_gateway_transactions
    FOR INSERT
    WITH CHECK (
        signature_verified = FALSE
        AND EXISTS (
            SELECT 1 FROM public.payments p
            WHERE p.id = payment_id
              AND public.is_parent_of_student(p.student_id)
              AND p.status = 'pending'
        )
    );

-- 3. Atomic RPC for Management to record verified offline/desk payments
--    (Cash, UPI desk, Card POS, Net Banking NEFT/RTGS) and issue receipt + audit log.
CREATE OR REPLACE FUNCTION public.record_offline_fee_payment(
    p_student_fee_account_id UUID,
    p_student_id UUID,
    p_amount_inr NUMERIC,
    p_payment_method TEXT,
    p_notes TEXT DEFAULT NULL
)
RETURNS TABLE (
    payment_id UUID,
    receipt_number TEXT
)
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_payment_id UUID;
    v_receipt_no TEXT;
    v_account public.student_fee_accounts%ROWTYPE;
    v_pending NUMERIC;
BEGIN
    IF NOT public.is_management() THEN
        RAISE EXCEPTION 'Unauthorized: management role required to record fee payments';
    END IF;

    IF p_amount_inr IS NULL OR p_amount_inr <= 0 THEN
        RAISE EXCEPTION 'Payment amount must be greater than zero';
    END IF;

    SELECT * INTO v_account
    FROM public.student_fee_accounts
    WHERE id = p_student_fee_account_id AND student_id = p_student_id
    FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Student fee account not found';
    END IF;

    v_pending := GREATEST(0, v_account.total_fee_inr - v_account.discount_inr - v_account.paid_inr);
    IF p_amount_inr > v_pending THEN
        RAISE EXCEPTION 'Payment amount exceeds pending fee balance';
    END IF;

    INSERT INTO public.payments (
        student_fee_account_id,
        student_id,
        amount_inr,
        payment_method,
        payment_mode,
        status,
        recorded_by,
        notes
    ) VALUES (
        p_student_fee_account_id,
        p_student_id,
        p_amount_inr,
        p_payment_method,
        'offline',
        'verified',
        auth.uid(),
        p_notes
    )
    RETURNING id INTO v_payment_id;

    UPDATE public.student_fee_accounts
    SET paid_inr = paid_inr + p_amount_inr
    WHERE id = p_student_fee_account_id;

    v_receipt_no := public.generate_receipt_number();

    INSERT INTO public.receipts (payment_id, receipt_number)
    VALUES (v_payment_id, v_receipt_no);

    INSERT INTO public.audit_logs (actor_user_id, action, entity_type, entity_id, details)
    VALUES (
        auth.uid(),
        'Recorded fee payment (' || p_payment_method || ') ₹' || p_amount_inr::TEXT,
        'payments',
        v_payment_id,
        jsonb_build_object('receipt_number', v_receipt_no, 'student_id', p_student_id, 'amount_inr', p_amount_inr)
    );

    RETURN QUERY SELECT v_payment_id, v_receipt_no;
END;
$$;

-- 4. Atomic RPC for Management to process a fee refund on a verified payment
CREATE OR REPLACE FUNCTION public.refund_fee_payment(
    p_payment_id UUID,
    p_reason TEXT DEFAULT 'Fee refund processed by management'
)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_payment public.payments%ROWTYPE;
BEGIN
    IF NOT public.is_management() THEN
        RAISE EXCEPTION 'Unauthorized: management role required to issue refunds';
    END IF;

    SELECT * INTO v_payment
    FROM public.payments
    WHERE id = p_payment_id
    FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Payment record not found';
    END IF;

    IF v_payment.status <> 'verified' THEN
        RAISE EXCEPTION 'Only verified payments can be refunded';
    END IF;

    UPDATE public.payments
    SET status = 'refunded',
        notes = COALESCE(notes || ' | ', '') || 'REFUND: ' || COALESCE(p_reason, 'Management refund')
    WHERE id = p_payment_id;

    UPDATE public.student_fee_accounts
    SET paid_inr = GREATEST(0, paid_inr - v_payment.amount_inr)
    WHERE id = v_payment.student_fee_account_id;

    INSERT INTO public.audit_logs (actor_user_id, action, entity_type, entity_id, details)
    VALUES (
        auth.uid(),
        'Refunded fee payment ₹' || v_payment.amount_inr::TEXT,
        'payments',
        p_payment_id,
        jsonb_build_object('reason', p_reason, 'student_id', v_payment.student_id, 'amount_inr', v_payment.amount_inr)
    );
END;
$$;
