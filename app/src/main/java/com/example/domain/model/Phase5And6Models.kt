package com.example.domain.model

enum class PaymentMethodOption(val dbValue: String, val label: String) {
    CASH("cash", "Cash"),
    UPI("upi", "UPI"),
    CARD("card", "Card"),
    NET_BANKING("net_banking", "Net Banking");

    companion object {
        fun fromDb(raw: String?): PaymentMethodOption =
            entries.firstOrNull { it.dbValue.equals(raw?.trim(), ignoreCase = true) } ?: CASH
    }
}

enum class PaymentModeOption(val dbValue: String, val label: String) {
    OFFLINE("offline", "School Counter (Offline)"),
    ONLINE("online", "Online Gateway");

    companion object {
        fun fromDb(raw: String?): PaymentModeOption =
            entries.firstOrNull { it.dbValue.equals(raw?.trim(), ignoreCase = true) } ?: OFFLINE
    }
}

enum class PaymentStatusOption(val dbValue: String, val label: String) {
    PENDING("pending", "Pending Verification"),
    VERIFIED("verified", "Verified"),
    FAILED("failed", "Failed"),
    REFUNDED("refunded", "Refunded");

    companion object {
        fun fromDb(raw: String?): PaymentStatusOption =
            entries.firstOrNull { it.dbValue.equals(raw?.trim(), ignoreCase = true) } ?: PENDING
    }
}

data class FeeCategoryItem(
    val id: String,
    val name: String,
    val description: String,
)

data class FeeStructureItem(
    val id: String,
    val academicYearId: String,
    val academicYearName: String,
    val classId: String,
    val className: String,
    val feeCategoryId: String,
    val categoryName: String,
    val amountInr: Double,
    val dueDate: String?,
)

data class StudentFeeAccountItem(
    val id: String,
    val studentId: String,
    val admissionNumber: String,
    val studentName: String,
    val classId: String,
    val className: String,
    val sectionName: String,
    val academicYearId: String,
    val academicYearName: String,
    val totalFeeInr: Double,
    val discountInr: Double,
    val paidInr: Double,
) {
    val netPayableInr: Double get() = (totalFeeInr - discountInr).coerceAtLeast(0.0)
    val pendingInr: Double get() = (netPayableInr - paidInr).coerceAtLeast(0.0)
}

data class FeePaymentRecord(
    val id: String,
    val studentFeeAccountId: String,
    val studentId: String,
    val studentName: String,
    val admissionNumber: String,
    val className: String,
    val sectionName: String,
    val amountInr: Double,
    val paymentMethod: PaymentMethodOption,
    val paymentMode: PaymentModeOption,
    val status: PaymentStatusOption,
    val paidAtLabel: String,
    val notes: String,
    val receiptNumber: String?,
    val gatewayOrderId: String?,
    val gatewayPaymentId: String?,
    val signatureVerified: Boolean,
)

data class FeeManagementState(
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val categories: List<FeeCategoryItem> = emptyList(),
    val structures: List<FeeStructureItem> = emptyList(),
    val accounts: List<StudentFeeAccountItem> = emptyList(),
    val payments: List<FeePaymentRecord> = emptyList(),
    val feedbackMessage: String? = null,
    val errorMessage: String? = null,
) {
    val totalCollectedInr: Double
        get() = payments.filter { it.status == PaymentStatusOption.VERIFIED }.sumOf { it.amountInr }

    val totalPendingInr: Double
        get() = accounts.sumOf { it.pendingInr }

    val totalRefundedInr: Double
        get() = payments.filter { it.status == PaymentStatusOption.REFUNDED }.sumOf { it.amountInr }
}

data class SchoolSettingsConfig(
    val id: String,
    val schoolName: String,
    val principalName: String = "Dr. Ananya Rao",
    val medium: String,
    val currencyCode: String,
    val currencySymbol: String,
    val address: String,
    val phone: String,
    val email: String,
    val gradeScale: List<GradeBand>,
)

data class UserPermissionRecord(
    val roleId: String,
    val userId: String,
    val fullName: String,
    val email: String,
    val mobileNumber: String = "",
    val role: UserRole,
    val isActive: Boolean,
)

data class NewUserAccountDraft(
    val fullName: String,
    val mobileNumber: String,
    val email: String,
    val role: UserRole,
    val initialPassword: String,
)

data class SecurityCheckItem(
    val id: String,
    val title: String,
    val detail: String,
    val passed: Boolean,
)

enum class ErpReportType(val title: String, val fileSlug: String) {
    DAILY_FEE_COLLECTION("Daily Fee Collection", "daily_fee_collection"),
    MONTHLY_FEE_COLLECTION("Monthly Fee Collection", "monthly_fee_collection"),
    PENDING_FEES("Pending Fees", "pending_fees"),
    STUDENT_DIRECTORY("Student Directory", "student_directory"),
    TEACHER_DIRECTORY("Teacher Directory", "teacher_directory"),
    ATTENDANCE_SUMMARY("Attendance Summary", "attendance_summary"),
}

data class ReportPreviewData(
    val reportType: ErpReportType,
    val generatedAtLabel: String,
    val headers: List<String>,
    val rows: List<List<String>>,
    val summaryLine: String,
)

data class AdminReportsState(
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val schoolSettings: SchoolSettingsConfig? = null,
    val announcements: List<AnnouncementSummary> = emptyList(),
    val auditLogs: List<ActivityLogSummary> = emptyList(),
    val permissions: List<UserPermissionRecord> = emptyList(),
    val timetables: List<TimetableSlotItem> = emptyList(),
    val securityChecks: List<SecurityCheckItem> = emptyList(),
    val activeReport: ReportPreviewData? = null,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null,
)
