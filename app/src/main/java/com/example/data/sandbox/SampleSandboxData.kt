package com.example.data.sandbox

import com.example.core.security.LoginRateLimiter
import com.example.core.security.PasswordSecurityUtil
import com.example.core.security.PhoneNumberNormalizer
import com.example.domain.model.AssignedClassSummary
import com.example.domain.model.LinkedChildSummary
import com.example.domain.model.ManagementDashboardData
import com.example.domain.model.NewUserAccountDraft
import com.example.domain.model.ParentDashboardData
import com.example.domain.model.StudentStatus
import com.example.domain.model.TeacherDashboardData
import com.example.domain.model.UserPermissionRecord
import com.example.domain.model.UserRole
import com.example.domain.model.UserSession
import java.util.Locale
import java.util.UUID

/**
 * Synthetic development-only sample sandbox used ONLY when Supabase credentials
 * are not configured in AI Studio Secrets.
 * Uses PBKDF2-SHA256 salted password hashes, +91 mobile login, rate limiting,
 * and single-use password recovery tokens. Contains zero real student PII.
 */
object SampleSandboxData {

    private const val SAMPLE_INITIAL_PASS = "SampleUser123!"

    data class SandboxAccountPreview(
        val mobileNumber: String,
        val displayMobile: String,
        val email: String,
        val fullName: String,
        val role: UserRole,
        val userId: String,
        val sampleHintPassword: String,
    )

    private data class StoredSandboxAccount(
        val userId: String,
        val roleId: String,
        val mobileNumber: String,
        val email: String,
        var fullName: String,
        var role: UserRole,
        var passwordHash: String,
        var isActive: Boolean = true,
    )

    private data class RecoveryChallenge(
        val mobileNumber: String,
        val codeHash: String,
        val expiresAtMs: Long,
        var failedAttempts: Int = 0,
    )

    val rateLimiter = LoginRateLimiter()

    private val storedAccounts = mutableListOf(
        StoredSandboxAccount(
            userId = "00000000-0000-0000-0000-000000000001",
            roleId = "ur-1",
            mobileNumber = "+919000000010",
            email = "principal@idealschool.example",
            fullName = "Dr. Ananya Rao",
            role = UserRole.MANAGEMENT,
            passwordHash = PasswordSecurityUtil.hashPassword(SAMPLE_INITIAL_PASS),
            isActive = true,
        ),
        StoredSandboxAccount(
            userId = "00000000-0000-0000-0000-000000000002",
            roleId = "ur-2",
            mobileNumber = "+919000010001",
            email = "teacher@idealschool.example",
            fullName = "Mr. Karthik Nair (Sample Teacher)",
            role = UserRole.TEACHER,
            passwordHash = PasswordSecurityUtil.hashPassword(SAMPLE_INITIAL_PASS),
            isActive = true,
        ),
        StoredSandboxAccount(
            userId = "00000000-0000-0000-0000-000000000003",
            roleId = "ur-3",
            mobileNumber = "+919000000001",
            email = "parent@idealschool.example",
            fullName = "Mrs. Meera Kulkarni (Sample Parent)",
            role = UserRole.PARENT,
            passwordHash = PasswordSecurityUtil.hashPassword(SAMPLE_INITIAL_PASS),
            isActive = true,
        ),
    )

    private val recoveryChallenges = mutableMapOf<String, RecoveryChallenge>()

    val sampleLoginCards: List<SandboxAccountPreview>
        get() = storedAccounts.take(3).map {
            SandboxAccountPreview(
                mobileNumber = it.mobileNumber,
                displayMobile = PhoneNumberNormalizer.formatDisplay(it.mobileNumber),
                email = it.email,
                fullName = it.fullName,
                role = it.role,
                userId = it.userId,
                sampleHintPassword = SAMPLE_INITIAL_PASS,
            )
        }

    fun authenticateByMobile(rawMobile: String, password: String): Result<UserSession> {
        val normalized = PhoneNumberNormalizer.normalizeIndianMobile(rawMobile)
            ?: return Result.failure(IllegalArgumentException("Enter a valid 10-digit Indian mobile number (+91)."))

        val limitCheck = rateLimiter.checkAllowed(normalized)
        if (!limitCheck.allowed) {
            return Result.failure(
                IllegalStateException(
                    "Too many failed login attempts. Please wait ${limitCheck.retryAfterSeconds}s or use Forgot Password."
                )
            )
        }

        val account = storedAccounts.firstOrNull { it.mobileNumber == normalized }
        if (account == null || !PasswordSecurityUtil.verifyPassword(password, account.passwordHash)) {
            val status = rateLimiter.recordFailure(normalized)
            val msg = if (!status.allowed) {
                "Account temporarily locked after repeated failed attempts. Retry in ${status.retryAfterSeconds}s."
            } else {
                "Invalid mobile number or password. (${status.remainingAttempts} attempt(s) left before cooldown)"
            }
            return Result.failure(IllegalArgumentException(msg))
        }

        if (!account.isActive) {
            return Result.failure(
                IllegalStateException("This account is disabled or pending authorization by School Management.")
            )
        }

        rateLimiter.recordSuccess(normalized)
        val now = System.currentTimeMillis()
        val displayName = if (account.role == UserRole.MANAGEMENT && account.userId == "00000000-0000-0000-0000-000000000001") {
            Phase5And6SandboxStore.getSchoolSettings().principalName
        } else {
            account.fullName
        }

        return Result.success(
            UserSession(
                userId = account.userId,
                email = account.email,
                fullName = displayName,
                role = account.role,
                accessToken = "sandbox-session-${UUID.randomUUID()}",
                isSandbox = true,
                mobileNumber = account.mobileNumber,
                sessionIssuedAtMs = now,
                sessionExpiresAtMs = now + 12L * 60L * 60L * 1000L,
            )
        )
    }

    /**
     * Backwards-compatible helper for existing unit tests using either mobile or email.
     */
    fun authenticate(identifier: String, password: String): UserSession? {
        val normalizedMobile = PhoneNumberNormalizer.normalizeIndianMobile(identifier)
        if (normalizedMobile != null) {
            return authenticateByMobile(normalizedMobile, password).getOrNull()
        }
        val byEmail = storedAccounts.firstOrNull { it.email.equals(identifier.trim(), ignoreCase = true) }
            ?: return null
        return authenticateByMobile(byEmail.mobileNumber, password).getOrNull()
    }

    fun changePassword(
        userId: String,
        currentPassword: String,
        newPassword: String,
    ): Result<Unit> {
        val account = storedAccounts.firstOrNull { it.userId == userId }
            ?: return Result.failure(IllegalArgumentException("Account not found."))
        if (!PasswordSecurityUtil.verifyPassword(currentPassword, account.passwordHash)) {
            return Result.failure(IllegalArgumentException("Current password is incorrect."))
        }
        val strengthError = PasswordSecurityUtil.validatePasswordStrength(newPassword)
        if (strengthError != null) {
            return Result.failure(IllegalArgumentException(strengthError))
        }
        if (currentPassword == newPassword) {
            return Result.failure(IllegalArgumentException("New password must be different from your current password."))
        }
        account.passwordHash = PasswordSecurityUtil.hashPassword(newPassword)
        rateLimiter.recordSuccess(account.mobileNumber)
        Phase5And6SandboxStore.recordExternalAudit(
            action = "Password changed for ${PhoneNumberNormalizer.formatDisplay(account.mobileNumber)}",
            entityType = "auth_security",
        )
        return Result.success(Unit)
    }

    /**
     * Initiates secure forgot-password recovery for a registered mobile number.
     * Generates a single-use, 10-minute verification code (hashed in memory).
     */
    fun initiatePasswordRecovery(rawMobile: String): Result<String> {
        val normalized = PhoneNumberNormalizer.normalizeIndianMobile(rawMobile)
            ?: return Result.failure(IllegalArgumentException("Enter a valid 10-digit registered mobile number (+91)."))

        val account = storedAccounts.firstOrNull { it.mobileNumber == normalized && it.isActive }
            ?: return Result.failure(
                IllegalArgumentException("No active authorized account found for ${PhoneNumberNormalizer.formatDisplay(normalized)}.")
            )

        val code = PasswordSecurityUtil.generateRecoveryCode()
        recoveryChallenges[normalized] = RecoveryChallenge(
            mobileNumber = normalized,
            codeHash = PasswordSecurityUtil.hashPassword(code),
            expiresAtMs = System.currentTimeMillis() + 10 * 60_000L,
            failedAttempts = 0,
        )
        Phase5And6SandboxStore.recordExternalAudit(
            action = "Initiated password recovery for ${PhoneNumberNormalizer.formatDisplay(account.mobileNumber)}",
            entityType = "auth_security",
        )
        return Result.success(code)
    }

    fun completePasswordRecovery(
        rawMobile: String,
        verificationCode: String,
        newPassword: String,
    ): Result<Unit> {
        val normalized = PhoneNumberNormalizer.normalizeIndianMobile(rawMobile)
            ?: return Result.failure(IllegalArgumentException("Invalid registered mobile number."))

        val challenge = recoveryChallenges[normalized]
            ?: return Result.failure(IllegalArgumentException("No active recovery request. Request a verification code first."))

        if (System.currentTimeMillis() > challenge.expiresAtMs) {
            recoveryChallenges.remove(normalized)
            return Result.failure(IllegalArgumentException("Recovery code has expired. Please request a new code."))
        }

        if (challenge.failedAttempts >= 5) {
            recoveryChallenges.remove(normalized)
            return Result.failure(IllegalArgumentException("Too many invalid recovery attempts. Request a new code."))
        }

        if (!PasswordSecurityUtil.verifyPassword(verificationCode.trim(), challenge.codeHash)) {
            challenge.failedAttempts += 1
            return Result.failure(IllegalArgumentException("Invalid recovery code. Please check and try again."))
        }

        val strengthError = PasswordSecurityUtil.validatePasswordStrength(newPassword)
        if (strengthError != null) {
            return Result.failure(IllegalArgumentException(strengthError))
        }

        val account = storedAccounts.firstOrNull { it.mobileNumber == normalized && it.isActive }
            ?: return Result.failure(IllegalArgumentException("Account is unavailable or inactive."))

        account.passwordHash = PasswordSecurityUtil.hashPassword(newPassword)
        recoveryChallenges.remove(normalized)
        rateLimiter.recordSuccess(normalized)
        Phase5And6SandboxStore.recordExternalAudit(
            action = "Completed password recovery for ${PhoneNumberNormalizer.formatDisplay(normalized)}",
            entityType = "auth_security",
        )
        return Result.success(Unit)
    }

    fun createAuthorizedAccount(draft: NewUserAccountDraft): Result<UserPermissionRecord> {
        val cleanName = draft.fullName.trim()
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Full name is required."))
        }
        val normalized = PhoneNumberNormalizer.normalizeIndianMobile(draft.mobileNumber)
            ?: return Result.failure(IllegalArgumentException("Enter a valid 10-digit mobile number (+91)."))

        val strengthError = PasswordSecurityUtil.validatePasswordStrength(draft.initialPassword)
        if (strengthError != null) {
            return Result.failure(IllegalArgumentException(strengthError))
        }

        if (storedAccounts.any { it.mobileNumber == normalized }) {
            return Result.failure(
                IllegalArgumentException("An account with mobile ${PhoneNumberNormalizer.formatDisplay(normalized)} already exists.")
            )
        }

        val userId = "usr-${UUID.randomUUID().toString().take(8)}"
        val roleId = "ur-${UUID.randomUUID().toString().take(8)}"
        val created = StoredSandboxAccount(
            userId = userId,
            roleId = roleId,
            mobileNumber = normalized,
            email = draft.email.trim(),
            fullName = cleanName,
            role = draft.role,
            passwordHash = PasswordSecurityUtil.hashPassword(draft.initialPassword),
            isActive = true,
        )
        storedAccounts.add(created)
        Phase5And6SandboxStore.recordExternalAudit(
            action = "Authorized ${draft.role.displayLabel} account for $cleanName (${PhoneNumberNormalizer.formatDisplay(normalized)})",
            entityType = "user_roles",
        )
        return Result.success(
            UserPermissionRecord(
                roleId = roleId,
                userId = userId,
                fullName = cleanName,
                email = created.email,
                mobileNumber = normalized,
                role = draft.role,
                isActive = true,
            )
        )
    }

    fun listPermissionRecords(): List<UserPermissionRecord> = storedAccounts.map {
        UserPermissionRecord(
            roleId = it.roleId,
            userId = it.userId,
            fullName = it.fullName,
            email = it.email,
            mobileNumber = it.mobileNumber,
            role = it.role,
            isActive = it.isActive,
        )
    }

    fun updateRole(roleId: String, newRole: UserRole) {
        val acct = storedAccounts.firstOrNull { it.roleId == roleId } ?: return
        acct.role = newRole
        Phase5And6SandboxStore.recordExternalAudit(
            action = "Updated role for ${acct.fullName} to ${newRole.displayLabel}",
            entityType = "user_roles",
        )
    }

    fun setAccountActive(roleId: String, active: Boolean) {
        val acct = storedAccounts.firstOrNull { it.roleId == roleId } ?: return
        acct.isActive = active
        Phase5And6SandboxStore.recordExternalAudit(
            action = "${if (active) "Authorized" else "Suspended"} account for ${acct.fullName}",
            entityType = "profiles",
        )
    }

    fun syncPrincipalDisplayName(newPrincipalName: String) {
        val clean = newPrincipalName.trim()
        if (clean.isBlank()) return
        storedAccounts.firstOrNull { it.userId == "00000000-0000-0000-0000-000000000001" }?.let {
            it.fullName = clean
        }
    }

    fun managementDashboard(): ManagementDashboardData {
        val snapshot = Phase2SandboxStore.snapshot()
        val settings = Phase5And6SandboxStore.getSchoolSettings()
        val activeStudents = snapshot.students.count { it.isActiveEnrollment }
        val transferredCount = snapshot.students.count { it.status == StudentStatus.TRANSFERRED }
        val activeTeachers = snapshot.teachers.count { it.accountStatus.dbValue == "active" }
        val activeYear = snapshot.academicYears.firstOrNull { it.isActive }?.name ?: "Configurable by Management"
        val feeSnap = Phase5And6SandboxStore.feeSnapshot()
        val collected = feeSnap.totalCollectedInr.toLong()
        val pending = feeSnap.totalPendingInr.toLong()
        val allAttHistory = snapshot.students.filter { it.isActiveEnrollment }
            .flatMap { Phase3SandboxStore.getStudentAttendanceHistory(it.id) }
        val attLabel = if (allAttHistory.isEmpty()) {
            "Ready (Mark Daily)"
        } else {
            val present = allAttHistory.count { it.status.dbValue == "present" || it.status.dbValue == "late" }
            String.format(Locale.US, "%.1f%%", (present * 100.0) / allAttHistory.size)
        }

        return ManagementDashboardData(
            schoolName = settings.schoolName,
            principalName = settings.principalName,
            academicYearLabel = activeYear,
            totalStudents = activeStudents,
            transferredStudentsCount = transferredCount,
            totalTeachers = activeTeachers,
            totalClasses = snapshot.classes.size,
            todayAttendancePercent = attLabel,
            feesCollectedInr = "₹%,d".format(collected),
            pendingFeesInr = "₹%,d".format(pending),
            recentAdmissionsCount = activeStudents,
            recentActivities = Phase5And6SandboxStore.listAuditLogs().take(6),
            announcements = Phase5And6SandboxStore.listAnnouncements(),
        )
    }

    fun teacherDashboard(teacherEmailOrMobile: String = "teacher@idealschool.example"): TeacherDashboardData {
        val (teacherId, scopedAssignments) = Phase3SandboxStore.getTeacherAssignments(teacherEmailOrMobile)
        val scopedStudents = Phase3SandboxStore.getScopedStudents(scopedAssignments)
        val homeworkCount = Phase3SandboxStore.listHomework(teacherId).size

        val classSummaries = scopedAssignments.map { a ->
            val count = scopedStudents.count { it.sectionId == a.sectionId }
            AssignedClassSummary(
                id = a.id,
                className = a.className,
                sectionName = a.sectionName,
                subjectName = a.subjectName,
                studentCount = count,
                isClassTeacher = a.isClassTeacher,
            )
        }

        return TeacherDashboardData(
            teacherCode = "TCH-SAMPLE-01",
            qualification = "M.Sc., B.Ed. (Sample)",
            assignedClasses = classSummaries,
            assignedStudentsCount = scopedStudents.distinctBy { it.id }.size,
            pendingHomeworkToReview = homeworkCount,
            upcomingPeriodsToday = scopedAssignments.size,
            announcements = Phase5And6SandboxStore.listAnnouncements().filter {
                it.targetRole == "all" || it.targetRole == "teacher"
            },
        )
    }

    fun parentDashboard(parentIdentifier: String = "+919000000001"): ParentDashboardData {
        val children = Phase4SandboxStore.getLinkedChildren(parentIdentifier)
        val transferredCount = Phase4SandboxStore.getTransferredLinkedChildrenNotices(parentIdentifier).size
        val feeSnap = Phase5And6SandboxStore.feeSnapshotForStudents(children.map { it.studentId }.toSet())
        val acctByStudent = feeSnap.accounts.associateBy { it.studentId }
        val summaries = children.map { child ->
            val att = Phase4SandboxStore.getAttendanceSummary(child.studentId)
            val pending = acctByStudent[child.studentId]?.pendingInr?.toLong() ?: 0L
            LinkedChildSummary(
                id = child.studentId,
                admissionNumber = child.admissionNumber,
                fullName = child.fullName,
                className = child.className,
                sectionName = child.sectionName,
                attendancePercent = String.format(Locale.US, "%.1f%%", att.percentage),
                pendingFeeInr = "₹%,d".format(pending),
            )
        }
        return ParentDashboardData(
            linkedChildren = summaries,
            transferredChildrenCount = transferredCount,
            unreadNotificationsCount = Phase4SandboxStore.listNotifications().count { !it.isRead },
            announcements = Phase5And6SandboxStore.listAnnouncements().filter {
                it.targetRole == "all" || it.targetRole == "parent"
            },
        )
    }
}
