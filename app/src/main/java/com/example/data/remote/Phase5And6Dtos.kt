package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class FeeCategoryDto(
    @Json(name = "id") val id: String,
    @Json(name = "name") val name: String,
    @Json(name = "description") val description: String? = null,
)

@JsonClass(generateAdapter = true)
data class FeeCategoryInsertDto(
    @Json(name = "name") val name: String,
    @Json(name = "description") val description: String? = null,
)

@JsonClass(generateAdapter = true)
data class FeeStructureFullDto(
    @Json(name = "id") val id: String,
    @Json(name = "academic_year_id") val academicYearId: String,
    @Json(name = "class_id") val classId: String,
    @Json(name = "fee_category_id") val feeCategoryId: String,
    @Json(name = "amount_inr") val amountInr: Double,
    @Json(name = "due_date") val dueDate: String? = null,
    @Json(name = "academic_years") val academicYearInfo: ClassNameDto? = null,
    @Json(name = "classes") val classInfo: ClassNameDto? = null,
    @Json(name = "fee_categories") val categoryInfo: FeeCategoryNameDto? = null,
)

@JsonClass(generateAdapter = true)
data class FeeCategoryNameDto(
    @Json(name = "name") val name: String,
)

@JsonClass(generateAdapter = true)
data class FeeStructureUpsertDto(
    @Json(name = "academic_year_id") val academicYearId: String,
    @Json(name = "class_id") val classId: String,
    @Json(name = "fee_category_id") val feeCategoryId: String,
    @Json(name = "amount_inr") val amountInr: Double,
    @Json(name = "due_date") val dueDate: String? = null,
)

@JsonClass(generateAdapter = true)
data class StudentFeeSummaryNestedDto(
    @Json(name = "id") val id: String,
    @Json(name = "admission_number") val admissionNumber: String,
    @Json(name = "full_name") val fullName: String,
    @Json(name = "class_id") val classId: String,
    @Json(name = "classes") val classInfo: ClassNameDto? = null,
    @Json(name = "sections") val sectionInfo: SectionNameDto? = null,
)

@JsonClass(generateAdapter = true)
data class StudentFeeAccountFullDto(
    @Json(name = "id") val id: String,
    @Json(name = "student_id") val studentId: String,
    @Json(name = "academic_year_id") val academicYearId: String,
    @Json(name = "total_fee_inr") val totalFeeInr: Double,
    @Json(name = "discount_inr") val discountInr: Double,
    @Json(name = "paid_inr") val paidInr: Double,
    @Json(name = "students") val studentInfo: StudentFeeSummaryNestedDto? = null,
    @Json(name = "academic_years") val academicYearInfo: ClassNameDto? = null,
)

@JsonClass(generateAdapter = true)
data class StudentFeeAccountUpsertDto(
    @Json(name = "student_id") val studentId: String,
    @Json(name = "academic_year_id") val academicYearId: String,
    @Json(name = "total_fee_inr") val totalFeeInr: Double,
    @Json(name = "discount_inr") val discountInr: Double = 0.0,
)

@JsonClass(generateAdapter = true)
data class ReceiptSummaryDto(
    @Json(name = "receipt_number") val receiptNumber: String,
    @Json(name = "issued_at") val issuedAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class GatewayTxSummaryDto(
    @Json(name = "gateway_order_id") val gatewayOrderId: String,
    @Json(name = "gateway_payment_id") val gatewayPaymentId: String? = null,
    @Json(name = "signature_verified") val signatureVerified: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class PaymentFullDto(
    @Json(name = "id") val id: String,
    @Json(name = "student_fee_account_id") val studentFeeAccountId: String,
    @Json(name = "student_id") val studentId: String,
    @Json(name = "amount_inr") val amountInr: Double,
    @Json(name = "payment_method") val paymentMethod: String,
    @Json(name = "payment_mode") val paymentMode: String,
    @Json(name = "status") val status: String,
    @Json(name = "paid_at") val paidAt: String? = null,
    @Json(name = "notes") val notes: String? = null,
    @Json(name = "students") val studentInfo: StudentFeeSummaryNestedDto? = null,
    @Json(name = "receipts") val receipts: List<ReceiptSummaryDto>? = null,
    @Json(name = "payment_gateway_transactions") val gatewayTransactions: List<GatewayTxSummaryDto>? = null,
)

@JsonClass(generateAdapter = true)
data class RecordOfflinePaymentRpcRequest(
    @Json(name = "p_student_fee_account_id") val studentFeeAccountId: String,
    @Json(name = "p_student_id") val studentId: String,
    @Json(name = "p_amount_inr") val amountInr: Double,
    @Json(name = "p_payment_method") val paymentMethod: String,
    @Json(name = "p_notes") val notes: String?,
)

@JsonClass(generateAdapter = true)
data class RecordOfflinePaymentRpcResponse(
    @Json(name = "payment_id") val paymentId: String,
    @Json(name = "receipt_number") val receiptNumber: String,
)

@JsonClass(generateAdapter = true)
data class RefundPaymentRpcRequest(
    @Json(name = "p_payment_id") val paymentId: String,
    @Json(name = "p_reason") val reason: String,
)

@JsonClass(generateAdapter = true)
data class OnlinePaymentInsertDto(
    @Json(name = "student_fee_account_id") val studentFeeAccountId: String,
    @Json(name = "student_id") val studentId: String,
    @Json(name = "amount_inr") val amountInr: Double,
    @Json(name = "payment_method") val paymentMethod: String,
    @Json(name = "payment_mode") val paymentMode: String = "online",
    @Json(name = "status") val status: String = "pending",
    @Json(name = "notes") val notes: String? = null,
)

@JsonClass(generateAdapter = true)
data class GatewayTxInsertDto(
    @Json(name = "payment_id") val paymentId: String,
    @Json(name = "provider") val provider: String,
    @Json(name = "gateway_order_id") val gatewayOrderId: String,
    @Json(name = "signature_verified") val signatureVerified: Boolean = false,
    @Json(name = "raw_status") val rawStatus: String = "created",
)

@JsonClass(generateAdapter = true)
data class VerifyGatewayRequestDto(
    @Json(name = "payment_id") val paymentId: String,
    @Json(name = "gateway_order_id") val gatewayOrderId: String,
    @Json(name = "gateway_payment_id") val gatewayPaymentId: String,
    @Json(name = "gateway_signature") val gatewaySignature: String,
)

@JsonClass(generateAdapter = true)
data class VerifyGatewayResponseDto(
    @Json(name = "verified") val verified: Boolean = false,
    @Json(name = "receipt_number") val receiptNumber: String? = null,
    @Json(name = "error") val error: String? = null,
)

@JsonClass(generateAdapter = true)
data class SchoolSettingsFullDto(
    @Json(name = "id") val id: String,
    @Json(name = "school_name") val schoolName: String,
    @Json(name = "principal_name") val principalName: String? = null,
    @Json(name = "medium") val medium: String = "English",
    @Json(name = "currency_code") val currencyCode: String = "INR",
    @Json(name = "currency_symbol") val currencySymbol: String = "₹",
    @Json(name = "address") val address: String? = null,
    @Json(name = "phone") val phone: String? = null,
    @Json(name = "email") val email: String? = null,
    @Json(name = "grade_scale_config") val gradeScaleConfig: List<GradeBandDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class SchoolSettingsUpdateDto(
    @Json(name = "school_name") val schoolName: String,
    @Json(name = "principal_name") val principalName: String,
    @Json(name = "address") val address: String?,
    @Json(name = "phone") val phone: String?,
    @Json(name = "email") val email: String?,
    @Json(name = "grade_scale_config") val gradeScaleConfig: List<GradeBandDto>,
)

@JsonClass(generateAdapter = true)
data class PrincipalNamePatchDto(
    @Json(name = "principal_name") val principalName: String,
)

@JsonClass(generateAdapter = true)
data class AnnouncementInsertDto(
    @Json(name = "title") val title: String,
    @Json(name = "body") val body: String,
    @Json(name = "target_role") val targetRole: String,
    @Json(name = "published_by") val publishedBy: String,
)

@JsonClass(generateAdapter = true)
data class UserRolePermissionDto(
    @Json(name = "id") val id: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "role") val role: String,
    @Json(name = "profiles") val profile: ProfileDto? = null,
)

@JsonClass(generateAdapter = true)
data class UserRoleUpdateDto(
    @Json(name = "role") val role: String,
)

@JsonClass(generateAdapter = true)
data class ProfileActivePatchDto(
    @Json(name = "is_active") val isActive: Boolean,
)

@JsonClass(generateAdapter = true)
data class TimetableInsertDto(
    @Json(name = "academic_year_id") val academicYearId: String,
    @Json(name = "class_id") val classId: String,
    @Json(name = "section_id") val sectionId: String,
    @Json(name = "subject_id") val subjectId: String,
    @Json(name = "teacher_id") val teacherId: String,
    @Json(name = "day_of_week") val dayOfWeek: Int,
    @Json(name = "period_number") val periodNumber: Int,
    @Json(name = "start_time") val startTime: String,
    @Json(name = "end_time") val endTime: String,
)
