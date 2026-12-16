// ============================================================================
// Supabase Edge Function: verify-payment-gateway
// Purpose: Server-side cryptographic verification of online fee payments.
//   - NEVER trust a frontend-only payment success response.
//   - Requires SUPABASE_SERVICE_ROLE_KEY & PAYMENT_GATEWAY_WEBHOOK_SECRET
//     configured in Supabase Edge Function Secrets (never inside Android APK).
// ============================================================================

import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

interface VerifyRequest {
  payment_id: string;
  gateway_order_id: string;
  gateway_payment_id: string;
  gateway_signature: string;
}

async function computeHmacSha256Hex(secret: string, payload: string): Promise<string> {
  const enc = new TextEncoder();
  const key = await crypto.subtle.importKey(
    "raw",
    enc.encode(secret),
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["sign"],
  );
  const sig = await crypto.subtle.sign("HMAC", key, enc.encode(payload));
  return Array.from(new Uint8Array(sig))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

function timingSafeEqual(a: string, b: string): boolean {
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) {
    diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  }
  return diff === 0;
}

Deno.serve(async (req: Request) => {
  if (req.method !== "POST") {
    return new Response(JSON.stringify({ error: "Method not allowed" }), { status: 405 });
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  const gatewaySecret = Deno.env.get("PAYMENT_GATEWAY_WEBHOOK_SECRET");

  if (!supabaseUrl || !serviceRoleKey || !gatewaySecret) {
    return new Response(
      JSON.stringify({ error: "Server payment gateway secrets are not configured" }),
      { status: 503 },
    );
  }

  const authHeader = req.headers.get("Authorization") ?? "";
  if (!authHeader.startsWith("Bearer ")) {
    return new Response(JSON.stringify({ error: "Missing bearer token" }), { status: 401 });
  }

  const body = (await req.json()) as VerifyRequest;
  if (!body.payment_id || !body.gateway_order_id || !body.gateway_payment_id || !body.gateway_signature) {
    return new Response(JSON.stringify({ error: "Missing gateway verification fields" }), { status: 400 });
  }

  const expectedSig = await computeHmacSha256Hex(
    gatewaySecret,
    `${body.gateway_order_id}|${body.gateway_payment_id}`,
  );
  if (!timingSafeEqual(expectedSig, body.gateway_signature)) {
    return new Response(JSON.stringify({ verified: false, error: "Invalid gateway signature" }), { status: 403 });
  }

  const admin = createClient(supabaseUrl, serviceRoleKey);

  const { data: payment, error: pErr } = await admin
    .from("payments")
    .select("id, student_fee_account_id, student_id, amount_inr, status")
    .eq("id", body.payment_id)
    .single();

  if (pErr || !payment) {
    return new Response(JSON.stringify({ error: "Payment record not found" }), { status: 404 });
  }
  if (payment.status === "verified") {
    return new Response(JSON.stringify({ verified: true, already_verified: true }), { status: 200 });
  }

  await admin
    .from("payment_gateway_transactions")
    .update({
      gateway_payment_id: body.gateway_payment_id,
      signature_verified: true,
      raw_status: "captured",
      verified_at: new Date().toISOString(),
    })
    .eq("payment_id", payment.id)
    .eq("gateway_order_id", body.gateway_order_id);

  await admin.from("payments").update({ status: "verified" }).eq("id", payment.id);

  const { data: acct } = await admin
    .from("student_fee_accounts")
    .select("paid_inr")
    .eq("id", payment.student_fee_account_id)
    .single();

  await admin
    .from("student_fee_accounts")
    .update({ paid_inr: Number(acct?.paid_inr ?? 0) + Number(payment.amount_inr) })
    .eq("id", payment.student_fee_account_id);

  const { data: receiptNo } = await admin.rpc("generate_receipt_number");
  await admin.from("receipts").insert({
    payment_id: payment.id,
    receipt_number: receiptNo ?? `RCPT-ONLINE-${Date.now()}`,
  });

  return new Response(
    JSON.stringify({ verified: true, payment_id: payment.id, receipt_number: receiptNo }),
    { status: 200, headers: { "Content-Type": "application/json" } },
  );
});
