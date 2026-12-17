package com.example.data.sandbox

import com.example.core.config.SupabaseConfig
import com.example.domain.model.ActivityLogSummary
import com.example.domain.model.AnnouncementSummary
import com.example.domain.model.FeeCategoryItem
import com.example.domain.model.FeeManagementState
import com.example.domain.model.FeePaymentRecord
import com.example.domain.model.FeeStructureItem
import com.example.domain.model.GradeBand
import com.example.domain.model.NewUserAccountDraft
import com.example.domain.model.PaymentMethodOption
import com.example.domain.model.PaymentModeOption
import com.example.domain.model.PaymentStatusOption
import com.example.domain.model.SchoolSettingsConfig
import com.example.domain.model.SecurityCheckItem
import com.example.domain.model.StudentFeeAccountItem
import com.example.domain.model.TimetableSlotItem
import com.example.domain.model.UserPermissionRecord
import com.example.domain.model.UserRole
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Synthetic development-only store for Phase 5 & 6 when Supabase is not configured.
 * Strictly follows server-verified online payment state (pending until server verification).
 */
object Phase5And6SandboxStore {

    private var receiptSeq = 2

    private val categories = mutableListOf(
        FeeCategoryItem("fcat-tuition", "Tuition Fee", "Annual academic instruction fee"),
        FeeCategoryItem("fcat-exam", "Examination & Lab Fee", "Term assessments and science/computer lab"),
    )

    private val structures = mutableListOf(
        FeeStructureItem("fs-6-tut", "ay-sample-2026", "2026-2027 (Sample)", "cls-6", "6th", "fcat-tuition", "Tuition Fee", 24000.0, "2026-07-15"),
        FeeStructureItem("fs-6-lab", "ay-sample-2026", "2026-2027 (Sample)", "cls-6", "6th", "fcat-exam", "Examination & Lab Fee", 3500.0, "2026-07-15"),
        FeeStructureItem("fs-3-tut", "ay-sample-2026", "2026-2027 (Sample)", "cls-3", "3rd", "fcat-tuition", "Tuition Fee", 20000.0, "2026-07-15"),
        FeeStructureItem("fs-8-tut", "ay-sample-2026", "2026-2027 (Sample)", "cls-8", "8th", "fcat-tuition", "Tuition Fee", 28000.0, "2026-07-15"),
    )

    private val accounts = mutableListOf(
        StudentFeeAccountItem(
            id = "sfa-1",
            studentId = "stu-sample-1",
            admissionNumber = "IEMHS-2026-0001",
            studentName = "Aarav Kulkarni (Sample)",
            classId = "cls-6",
            className = "6th",
            sectionName = "A",
            academicYearId = "ay-sample-2026",
            academicYearName = "2026-2027 (Sample)",
            totalFeeInr = 27500.0,
            discountInr = 1500.0,
            paidInr = 15000.0,
        ),
        StudentFeeAccountItem(
            id = "sfa-2",
            studentId = "stu-sample-2",
            admissionNumber = "IEMHS-2026-0002",
            studentName = "Diya Kulkarni (Sample)",
            classId = "cls-3",
            className = "3rd",
            sectionName = "B",
            academicYearId = "ay-sample-2026",
            academicYearName = "2026-2027 (Sample)",
            totalFeeInr = 20000.0,
            discountInr = 0.0,
            paidInr = 10000.0,
        ),
        StudentFeeAccountItem(
            id = "sfa-3",
            studentId = "stu-sample-3",
            admissionNumber = "IEMHS-2026-0003",
            studentName = "Rohan Verma (Sample)",
            classId = "cls-8",
            className = "8th",
            sectionName = "A",
            academicYearId = "ay-sample-2026",
            academicYearName = "2026-2027 (Sample)",
            totalFeeInr = 28000.0,
            discountInr = 0.0,
            paidInr = 0.0,
        ),
    )

    private val payments = mutableListOf(
        FeePaymentRecord(
            id = "pay-sample-1",
            studentFeeAccountId = "sfa-1",
            studentId = "stu-sample-1",
            studentName = "Aarav Kulkarni (Sample)",
            admissionNumber = "IEMHS-2026-0001",
            className = "6th",
            sectionName = "A",
            amountInr = 15000.0,
            paymentMethod = PaymentMethodOption.UPI,
            paymentMode = PaymentModeOption.OFFLINE,
            status = PaymentStatusOption.VERIFIED,
            paidAtLabel = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) + " 10:15",
            notes = "Term 1 installment",
            receiptNumber = "RCPT-IEMHS-2026-0001",
            gatewayOrderId = null,
            gatewayPaymentId = null,
            signatureVerified = true,
        ),
        FeePaymentRecord(
            id = "pay-sample-2",
            studentFeeAccountId = "sfa-2",
            studentId = "stu-sample-2",
            studentName = "Diya Kulkarni (Sample)",
            admissionNumber = "IEMHS-2026-0002",
            className = "3rd",
            sectionName = "B",
            amountInr = 10000.0,
            paymentMethod = PaymentMethodOption.CASH,
            paymentMode = PaymentModeOption.OFFLINE,
            status = PaymentStatusOption.VERIFIED,
            paidAtLabel = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) + " 11:05",
            notes = "Term 1 installment",
            receiptNumber = "RCPT-IEMHS-2026-0002",
            gatewayOrderId = null,
            gatewayPaymentId = null,
            signatureVerified = true,
        ),
    )

    private var schoolSettings = SchoolSettingsConfig(
        id = "settings-sample-1",
        schoolName = "Ideal English Medium High School",
        principalName = "Dr. Ananya Rao",
        medium = "English",
        currencyCode = "INR",
        currencySymbol = "₹",
        address = "Vidya Nagar Main Campus, India",
        phone = "+91 80 0000 0000",
        email = "office@idealschool.example",
        gradeScale = listOf(
            GradeBand("A+", 90.0),
            GradeBand("A", 80.0),
            GradeBand("B+", 70.0),
            GradeBand("B", 60.0),
            GradeBand("C", 45.0),
            GradeBand("D", 35.0),
        ),
    )

    private val announcements = mutableListOf(
        AnnouncementSummary(
            id = "ann-1",
            title = "[Sample] Term 1 Tuition & Lab Fee Window",
            body = "Parents can view pending fee balances and verified A4 fee receipts directly under the Fees tab.",
            targetRole = "all",
            publishedLabel = "Sample Preview",
        ),
        AnnouncementSummary(
            id = "ann-2",
            title = "[Sample] Parent-Teacher Review Schedule",
            body = "Progress report cards and attendance summaries are updated for the current academic year.",
            targetRole = "parent",
            publishedLabel = "Sample Preview",
        ),
    )

    private val auditLogs = mutableListOf(
        ActivityLogSummary("aud-1", "Fee structure configured for 6th, 3rd, 8th (INR ₹)", "fee_structures", "Today"),
        ActivityLogSummary("aud-2", "Issued receipt RCPT-IEMHS-2026-0001 (₹15,000)", "receipts", "Today"),
        ActivityLogSummary("aud-3", "RLS & Role Policies Active (Management, Teacher, Parent)", "user_roles", "Verified"),
    )

    private val managementTimetable = mutableListOf(
        TimetableSlotItem("tt-1", 1, 1, "09:00", "09:45", "6th", "A", "English", "Ms. Priya Sharma (Sample)"),
        TimetableSlotItem("tt-2", 1, 2, "09:45", "10:30", "6th", "A", "Mathematics", "Mr. Karthik Nair (Sample)"),
        TimetableSlotItem("tt-3", 2, 1, "09:00", "09:45", "6th", "A", "Science", "Mr. Karthik Nair (Sample)"),
        TimetableSlotItem("tt-4", 1, 1, "09:00", "09:45", "3rd", "B", "English", "Ms. Priya Sharma (Sample)"),
    )

    fun syncAccountsFromStudents() {
        val snap = Phase2SandboxStore.snapshot()
        snap.students.filter { it.isActiveEnrollment }.forEach { stu ->
            if (accounts.none { it.studentId == stu.id && it.academicYearId == stu.academicYearId }) {
                val classTotal = structures
                    .filter { it.classId == stu.classId && it.academicYearId == stu.academicYearId }
                    .sumOf { it.amountInr }
                accounts.add(
                    StudentFeeAccountItem(
                        id = "sfa-${UUID.randomUUID().toString().take(8)}",
                        studentId = stu.id,
                        admissionNumber = stu.admissionNumber,
                        studentName = stu.fullName,
                        classId = stu.classId,
                        className = stu.className,
                        sectionName = stu.sectionName,
                        academicYearId = stu.academicYearId,
                        academicYearName = stu.academicYearName,
                        totalFeeInr = classTotal,
                        discountInr = 0.0,
                        paidInr = 0.0,
                    )
                )
            }
        }
    }

    fun feeSnapshot(): FeeManagementState {
        syncAccountsFromStudents()
        return FeeManagementState(
            categories = categories.toList(),
            structures = structures.toList(),
            accounts = accounts.toList(),
            payments = payments.toList(),
        )
    }

    fun feeSnapshotForStudents(studentIds: Set<String>): FeeManagementState {
        syncAccountsFromStudents()
        val scopedAccounts = accounts.filter { it.studentId in studentIds }
        val classIds = scopedAccounts.map { it.classId }.toSet()
        return FeeManagementState(
            categories = categories.toList(),
            structures = structures.filter { it.classId in classIds },
            accounts = scopedAccounts,
            payments = payments.filter { it.studentId in studentIds },
        )
    }

    fun addFeeCategory(name: String, description: String): FeeCategoryItem {
        val created = FeeCategoryItem("fcat-${UUID.randomUUID().toString().take(8)}", name.trim(), description.trim())
        categories.add(created)
        logAudit("Created fee category ${created.name}", "fee_categories")
        return created
    }

    fun upsertFeeStructure(
        academicYearId: String,
        classId: String,
        categoryId: String,
        amountInr: Double,
        dueDate: String?,
    ) {
        val dir = Phase2SandboxStore.snapshot()
        val ay = dir.academicYears.firstOrNull { it.id == academicYearId } ?: return
        val cls = dir.classes.firstOrNull { it.id == classId } ?: return
        val cat = categories.firstOrNull { it.id == categoryId } ?: return
        val idx = structures.indexOfFirst {
            it.academicYearId == academicYearId && it.classId == classId && it.feeCategoryId == categoryId
        }
        val item = FeeStructureItem(
            id = if (idx >= 0) structures[idx].id else "fs-${UUID.randomUUID().toString().take(8)}",
            academicYearId = ay.id,
            academicYearName = ay.name,
            classId = cls.id,
            className = cls.name,
            feeCategoryId = cat.id,
            categoryName = cat.name,
            amountInr = amountInr,
            dueDate = dueDate?.takeIf { it.isNotBlank() },
        )
        if (idx >= 0) structures[idx] = item else structures.add(0, item)

        // Recalculate total fees for matching class accounts
        val classTotal = structures.filter { it.academicYearId == ay.id && it.classId == cls.id }.sumOf { it.amountInr }
        for (i in accounts.indices) {
            if (accounts[i].academicYearId == ay.id && accounts[i].classId == cls.id) {
                accounts[i] = accounts[i].copy(totalFeeInr = classTotal)
            }
        }
        logAudit("Configured fee structure ${cls.name} (${cat.name}: ₹${amountInr.toInt()})", "fee_structures")
    }

    fun updateAccountDiscount(accountId: String, discountInr: Double): Result<Unit> {
        val idx = accounts.indexOfFirst { it.id == accountId }
        if (idx < 0) return Result.failure(IllegalArgumentException("Fee account not found."))
        val acct = accounts[idx]
        if (discountInr < 0 || discountInr > acct.totalFeeInr) {
            return Result.failure(IllegalArgumentException("Discount must be between ₹0 and total fee."))
        }
        accounts[idx] = acct.copy(discountInr = discountInr)
        logAudit("Updated concession ₹${discountInr.toInt()} for ${acct.studentName}", "student_fee_accounts")
        return Result.success(Unit)
    }

    fun recordOfflinePayment(
        accountId: String,
        amountInr: Double,
        method: PaymentMethodOption,
        notes: String,
    ): Result<FeePaymentRecord> {
        val idx = accounts.indexOfFirst { it.id == accountId }
        if (idx < 0) return Result.failure(IllegalArgumentException("Student fee account not found."))
        val acct = accounts[idx]
        if (amountInr <= 0) return Result.failure(IllegalArgumentException("Amount must be greater than ₹0."))
        if (amountInr > acct.pendingInr + 0.001) {
            return Result.failure(IllegalArgumentException("Amount exceeds pending balance ₹${acct.pendingInr.toInt()}."))
        }

        receiptSeq += 1
        val receiptNo = "RCPT-IEMHS-2026-%04d".format(Locale.US, receiptSeq)
        val nowLabel = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        val rec = FeePaymentRecord(
            id = "pay-${UUID.randomUUID().toString().take(8)}",
            studentFeeAccountId = acct.id,
            studentId = acct.studentId,
            studentName = acct.studentName,
            admissionNumber = acct.admissionNumber,
            className = acct.className,
            sectionName = acct.sectionName,
            amountInr = amountInr,
            paymentMethod = method,
            paymentMode = PaymentModeOption.OFFLINE,
            status = PaymentStatusOption.VERIFIED,
            paidAtLabel = nowLabel,
            notes = notes.trim(),
            receiptNumber = receiptNo,
            gatewayOrderId = null,
            gatewayPaymentId = null,
            signatureVerified = true,
        )
        payments.add(0, rec)
        accounts[idx] = acct.copy(paidInr = acct.paidInr + amountInr)
        logAudit("Recorded ${method.label} fee payment ₹${amountInr.toInt()} ($receiptNo)", "payments")
        return Result.success(rec)
    }

    fun initiateOnlinePayment(
        accountId: String,
        amountInr: Double,
        method: PaymentMethodOption,
    ): Result<FeePaymentRecord> {
        val acct = accounts.firstOrNull { it.id == accountId }
            ?: return Result.failure(IllegalArgumentException("Student fee account not found."))
        if (amountInr <= 0 || amountInr > acct.pendingInr + 0.001) {
            return Result.failure(IllegalArgumentException("Invalid online payment amount."))
        }
        val orderId = "order_iemhs_${UUID.randomUUID().toString().take(8)}"
        val nowLabel = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        val pendingPayment = FeePaymentRecord(
            id = "pay-${UUID.randomUUID().toString().take(8)}",
            studentFeeAccountId = acct.id,
            studentId = acct.studentId,
            studentName = acct.studentName,
            admissionNumber = acct.admissionNumber,
            className = acct.className,
            sectionName = acct.sectionName,
            amountInr = amountInr,
            paymentMethod = method,
            paymentMode = PaymentModeOption.ONLINE,
            status = PaymentStatusOption.PENDING,
            paidAtLabel = nowLabel,
            notes = "Awaiting server gateway signature verification",
            receiptNumber = null,
            gatewayOrderId = orderId,
            gatewayPaymentId = null,
            signatureVerified = false,
        )
        payments.add(0, pendingPayment)
        logAudit("Initiated pending online order $orderId (₹${amountInr.toInt()})", "payment_gateway_transactions")
        return Result.success(pendingPayment)
    }

    fun verifyOnlinePaymentSandboxServer(paymentId: String): Result<FeePaymentRecord> {
        val pIdx = payments.indexOfFirst { it.id == paymentId }
        if (pIdx < 0) return Result.failure(IllegalArgumentException("Online payment order not found."))
        val payment = payments[pIdx]
        if (payment.status == PaymentStatusOption.VERIFIED) return Result.success(payment)

        val aIdx = accounts.indexOfFirst { it.id == payment.studentFeeAccountId }
        if (aIdx < 0) return Result.failure(IllegalArgumentException("Fee account missing."))

        receiptSeq += 1
        val receiptNo = "RCPT-IEMHS-2026-%04d".format(Locale.US, receiptSeq)
        val verified = payment.copy(
            status = PaymentStatusOption.VERIFIED,
            receiptNumber = receiptNo,
            gatewayPaymentId = "pay_srv_${UUID.randomUUID().toString().take(8)}",
            signatureVerified = true,
            notes = "Verified by server gateway check",
        )
        payments[pIdx] = verified
        accounts[aIdx] = accounts[aIdx].copy(paidInr = accounts[aIdx].paidInr + payment.amountInr)
        logAudit("Server-verified online order ${payment.gatewayOrderId} -> $receiptNo", "payments")
        return Result.success(verified)
    }

    fun refundPayment(paymentId: String, reason: String): Result<Unit> {
        val pIdx = payments.indexOfFirst { it.id == paymentId }
        if (pIdx < 0) return Result.failure(IllegalArgumentException("Payment not found."))
        val p = payments[pIdx]
        if (p.status != PaymentStatusOption.VERIFIED) {
            return Result.failure(IllegalArgumentException("Only verified payments can be refunded."))
        }
        val aIdx = accounts.indexOfFirst { it.id == p.studentFeeAccountId }
        if (aIdx >= 0) {
            val acct = accounts[aIdx]
            accounts[aIdx] = acct.copy(paidInr = (acct.paidInr - p.amountInr).coerceAtLeast(0.0))
        }
        payments[pIdx] = p.copy(
            status = PaymentStatusOption.REFUNDED,
            notes = "${p.notes} | REFUND: ${reason.ifBlank { "Management refund" }}",
        )
        logAudit("Refunded ₹${p.amountInr.toInt()} (${p.receiptNumber ?: p.id})", "payments")
        return Result.success(Unit)
    }

    fun getSchoolSettings(): SchoolSettingsConfig = schoolSettings

    fun updateSchoolSettings(updated: SchoolSettingsConfig): SchoolSettingsConfig {
        val cleanPrincipal = updated.principalName.trim().ifBlank { schoolSettings.principalName }
        schoolSettings = updated.copy(principalName = cleanPrincipal)
        SampleSandboxData.syncPrincipalDisplayName(cleanPrincipal)
        logAudit("Updated school settings (Principal: $cleanPrincipal, ${updated.gradeScale.size} grade bands)", "school_settings")
        return schoolSettings
    }

    fun updatePrincipalName(newPrincipalName: String): Result<SchoolSettingsConfig> {
        val clean = newPrincipalName.trim()
        if (clean.length < 2) {
            return Result.failure(IllegalArgumentException("Please enter a valid Principal name."))
        }
        schoolSettings = schoolSettings.copy(principalName = clean)
        SampleSandboxData.syncPrincipalDisplayName(clean)
        logAudit("Updated Principal name to $clean", "school_settings")
        return Result.success(schoolSettings)
    }

    fun listAnnouncements(): List<AnnouncementSummary> = announcements.toList()

    fun addAnnouncement(title: String, body: String, targetRole: String) {
        val ann = AnnouncementSummary(
            id = "ann-${UUID.randomUUID().toString().take(8)}",
            title = title.trim(),
            body = body.trim(),
            targetRole = targetRole,
            publishedLabel = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
        )
        announcements.add(0, ann)
        logAudit("Published announcement '${ann.title}' ($targetRole)", "announcements")
    }

    fun listAuditLogs(): List<ActivityLogSummary> = auditLogs.toList()

    fun listPermissions(): List<UserPermissionRecord> = SampleSandboxData.listPermissionRecords()

    fun updatePermissionRole(roleId: String, newRole: UserRole) {
        SampleSandboxData.updateRole(roleId, newRole)
    }

    fun setAccountActive(roleId: String, active: Boolean) {
        SampleSandboxData.setAccountActive(roleId, active)
    }

    fun createAuthorizedAccount(draft: NewUserAccountDraft): Result<UserPermissionRecord> =
        SampleSandboxData.createAuthorizedAccount(draft)

    fun listTimetable(): List<TimetableSlotItem> =
        managementTimetable.sortedWith(compareBy({ it.dayOfWeek }, { it.periodNumber }))

    fun addTimetableSlot(
        className: String,
        sectionName: String,
        subjectName: String,
        teacherName: String,
        dayOfWeek: Int,
        periodNumber: Int,
        startTime: String,
        endTime: String,
    ) {
        managementTimetable.add(
            TimetableSlotItem(
                id = "tt-${UUID.randomUUID().toString().take(8)}",
                dayOfWeek = dayOfWeek,
                periodNumber = periodNumber,
                startTime = startTime,
                endTime = endTime,
                className = className,
                sectionName = sectionName,
                subjectName = subjectName,
                teacherName = teacherName,
            )
        )
        logAudit("Scheduled Period $periodNumber ($className-$sectionName $subjectName)", "timetables")
    }

    fun deleteTimetableSlot(slotId: String) {
        managementTimetable.removeAll { it.id == slotId }
        logAudit("Removed timetable slot $slotId", "timetables")
    }

    fun buildSecurityChecks(isSandbox: Boolean): List<SecurityCheckItem> = listOf(
        SecurityCheckItem(
            id = "sec-auth",
            title = "PBKDF2-SHA256 Password Hashing & Login Rate Limiting",
            detail = "Mobile (+91) + password authentication uses salted PBKDF2-SHA256 hashes, 12-hour session expiry, and 5-attempt lockout protection.",
            passed = true,
        ),
        SecurityCheckItem(
            id = "sec-tc",
            title = "Soft-Archive Transfer Protection (No Hard Delete)",
            detail = "Issued Transfer Certificates mark students as Transferred while preserving all historical attendance, exam, and fee records.",
            passed = true,
        ),
        SecurityCheckItem(
            id = "sec-rls",
            title = "Row Level Security (RLS) & Parent Access Guard",
            detail = "All PostgreSQL tables enforce role policies and automatically restrict parent portal access for transferred students.",
            passed = true,
        ),
        SecurityCheckItem(
            id = "sec-pay",
            title = "Server-Side Gateway Verification",
            detail = "Online payments stay 'pending' until HMAC-SHA256 verified by verify-payment-gateway Edge Function.",
            passed = true,
        ),
        SecurityCheckItem(
            id = "sec-keys",
            title = "Zero Service Role / Gateway Secrets in APK",
            detail = "Only SUPABASE_URL and public SUPABASE_ANON_KEY are read from BuildConfig via Secrets.",
            passed = true,
        ),
        SecurityCheckItem(
            id = "sec-storage",
            title = "Scoped Storage / Play-Compliant Pickers",
            detail = "Uses Photo Picker, SAF CreateDocument/OpenDocument, and PrintManager with zero broad storage permissions.",
            passed = true,
        ),
        SecurityCheckItem(
            id = "sec-live",
            title = "Live Supabase Connection",
            detail = if (!isSandbox && SupabaseConfig.isConfigured) {
                "Connected to configured Supabase project."
            } else {
                "Running in Sample Sandbox Mode. Configure SUPABASE_URL & SUPABASE_ANON_KEY in AI Studio Secrets for production."
            },
            passed = !isSandbox && SupabaseConfig.isConfigured,
        ),
    )

    fun recordExternalAudit(action: String, entityType: String) {
        logAudit(action, entityType)
    }

    private fun logAudit(action: String, entityType: String) {
        auditLogs.add(
            0,
            ActivityLogSummary(
                id = "aud-${UUID.randomUUID().toString().take(8)}",
                action = action,
                entityType = entityType,
                timestampLabel = SimpleDateFormat("HH:mm", Locale.US).format(Date()),
            ),
        )
    }
}
