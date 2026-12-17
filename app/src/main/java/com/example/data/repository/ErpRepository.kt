package com.example.data.repository

import com.example.core.config.SupabaseConfig
import com.example.core.security.LoginRateLimiter
import com.example.core.security.PasswordSecurityUtil
import com.example.core.security.PhoneNumberNormalizer
import com.example.data.local.SessionPreferences
import com.example.data.remote.PasswordSignInRequest
import com.example.data.remote.PhoneRecoveryOtpRequest
import com.example.data.remote.PhoneRecoveryVerifyRequest
import com.example.data.remote.SupabaseApiService
import com.example.data.remote.SupabaseClientFactory
import com.example.data.remote.UpdateUserPasswordRequest
import com.example.data.sandbox.Phase5And6SandboxStore
import com.example.data.sandbox.SampleSandboxData
import com.example.domain.model.ActivityLogSummary
import com.example.domain.model.AnnouncementSummary
import com.example.domain.model.AssignedClassSummary
import com.example.domain.model.DashboardUiState
import com.example.domain.model.LinkedChildSummary
import com.example.domain.model.ManagementDashboardData
import com.example.domain.model.ParentDashboardData
import com.example.domain.model.TeacherDashboardData
import com.example.domain.model.UserRole
import com.example.domain.model.UserSession
import kotlinx.coroutines.flow.Flow
import okhttp3.Headers
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface AuthResult {
    data class Success(val session: UserSession) : AuthResult
    data class Error(val message: String) : AuthResult
}

data class PasswordRecoveryInitResult(
    val message: String,
    val sandboxPreviewCode: String? = null,
)

class ErpRepository(
    private val sessionPreferences: SessionPreferences,
    private val apiService: SupabaseApiService? = SupabaseClientFactory.create(),
    private val rateLimiter: LoginRateLimiter = SampleSandboxData.rateLimiter,
) {
    val sessionFlow: Flow<UserSession?> = sessionPreferences.sessionFlow

    val isSupabaseConfigured: Boolean
        get() = SupabaseConfig.isConfigured && apiService != null

    suspend fun signIn(mobileInput: String, password: String): AuthResult {
        if (mobileInput.isBlank() || password.isBlank()) {
            return AuthResult.Error("Please enter both your registered mobile number and password.")
        }

        val normalizedMobile = PhoneNumberNormalizer.normalizeIndianMobile(mobileInput)
            ?: return AuthResult.Error("Enter a valid 10-digit Indian mobile number (+91).")

        val limitStatus = rateLimiter.checkAllowed(normalizedMobile)
        if (!limitStatus.allowed) {
            return AuthResult.Error(
                "Too many failed login attempts. Try again in ${limitStatus.retryAfterSeconds} seconds or use Forgot Password."
            )
        }

        val api = apiService
        if (!isSupabaseConfigured || api == null) {
            return SampleSandboxData.authenticateByMobile(normalizedMobile, password)
                .fold(
                    onSuccess = { session ->
                        sessionPreferences.saveSession(session)
                        AuthResult.Success(session)
                    },
                    onFailure = { err ->
                        AuthResult.Error(err.message ?: "Invalid registered mobile number or password.")
                    },
                )
        }

        return try {
            val authResponse = api.signInWithPassword(
                PasswordSignInRequest(phone = normalizedMobile, password = password)
            )
            if (!authResponse.isSuccessful || authResponse.body() == null) {
                val postFail = rateLimiter.recordFailure(normalizedMobile)
                val msg = if (!postFail.allowed) {
                    "Too many failed attempts. Login locked for ${postFail.retryAfterSeconds}s."
                } else {
                    "Invalid registered mobile number or password. (${postFail.remainingAttempts} attempt(s) remaining)"
                }
                return AuthResult.Error(msg)
            }

            val authBody = authResponse.body()!!
            val bearer = "Bearer ${authBody.accessToken}"
            val userId = authBody.user.id

            val rolesResp = api.getUserRoles(bearerToken = bearer, userIdFilter = "eq.$userId")
            val roleDto = rolesResp.body()?.firstOrNull()
            val role = UserRole.fromDb(roleDto?.role)
                ?: return AuthResult.Error(
                    "Your account is not authorized with an ERP role yet. Contact school management."
                )

            val profileResp = api.getProfile(bearerToken = bearer, idFilter = "eq.$userId")
            val profile = profileResp.body()?.firstOrNull()
            if (profile != null && !profile.isActive) {
                return AuthResult.Error("This account is inactive or suspended. Contact school management.")
            }

            rateLimiter.recordSuccess(normalizedMobile)
            val now = System.currentTimeMillis()
            val ttlMs = (authBody.expiresIn ?: 3600L).coerceAtLeast(300L) * 1000L
            val session = UserSession(
                userId = userId,
                email = authBody.user.email ?: profile?.email.orEmpty(),
                fullName = profile?.fullName ?: PhoneNumberNormalizer.formatDisplay(normalizedMobile),
                role = role,
                accessToken = authBody.accessToken,
                isSandbox = false,
                mobileNumber = normalizedMobile,
                sessionIssuedAtMs = now,
                sessionExpiresAtMs = now + ttlMs,
            )
            sessionPreferences.saveSession(session)
            AuthResult.Success(session)
        } catch (e: Exception) {
            AuthResult.Error("Unable to reach authentication service: ${e.localizedMessage ?: "Network error"}")
        }
    }

    suspend fun changePassword(
        session: UserSession,
        currentPassword: String,
        newPassword: String,
    ): Result<Unit> {
        val strengthError = PasswordSecurityUtil.validatePasswordStrength(newPassword)
        if (strengthError != null) {
            return Result.failure(IllegalArgumentException(strengthError))
        }
        val api = apiService
        if (session.isSandbox || !isSupabaseConfigured || api == null) {
            return SampleSandboxData.changePassword(session.userId, currentPassword, newPassword)
        }

        return runCatching {
            val verifyMobile = PhoneNumberNormalizer.normalizeIndianMobile(session.mobileNumber)
            val verifyResp = api.signInWithPassword(
                PasswordSignInRequest(
                    phone = verifyMobile,
                    email = if (verifyMobile == null) session.email else null,
                    password = currentPassword,
                )
            )
            if (!verifyResp.isSuccessful || verifyResp.body() == null) {
                error("Current password verification failed.")
            }
            val freshToken = verifyResp.body()!!.accessToken
            val updateResp = api.updateUserPassword(
                bearerToken = "Bearer $freshToken",
                request = UpdateUserPasswordRequest(password = newPassword),
            )
            if (!updateResp.isSuccessful) {
                error("Unable to update password right now. Please try again.")
            }
        }
    }

    suspend fun initiatePasswordRecovery(rawMobile: String): Result<PasswordRecoveryInitResult> {
        val normalized = PhoneNumberNormalizer.normalizeIndianMobile(rawMobile)
            ?: return Result.failure(IllegalArgumentException("Enter a valid 10-digit registered mobile number (+91)."))

        val api = apiService
        if (!isSupabaseConfigured || api == null) {
            return SampleSandboxData.initiatePasswordRecovery(normalized).map { previewCode ->
                PasswordRecoveryInitResult(
                    message = "Secure recovery code generated for ${PhoneNumberNormalizer.formatDisplay(normalized)}.",
                    sandboxPreviewCode = previewCode,
                )
            }
        }

        return runCatching {
            val resp = api.requestPhoneRecoveryOtp(PhoneRecoveryOtpRequest(phone = normalized, createUser = false))
            if (!resp.isSuccessful) {
                error("Unable to initiate recovery for ${PhoneNumberNormalizer.formatDisplay(normalized)}. Ensure your mobile is registered.")
            }
            PasswordRecoveryInitResult(
                message = "A one-time recovery verification code has been sent to ${PhoneNumberNormalizer.formatDisplay(normalized)}.",
                sandboxPreviewCode = null,
            )
        }
    }

    suspend fun completePasswordRecovery(
        rawMobile: String,
        verificationCode: String,
        newPassword: String,
    ): Result<Unit> {
        val normalized = PhoneNumberNormalizer.normalizeIndianMobile(rawMobile)
            ?: return Result.failure(IllegalArgumentException("Enter a valid 10-digit registered mobile number (+91)."))
        if (verificationCode.trim().length < 6) {
            return Result.failure(IllegalArgumentException("Enter the 6-digit verification code."))
        }
        val strengthError = PasswordSecurityUtil.validatePasswordStrength(newPassword)
        if (strengthError != null) {
            return Result.failure(IllegalArgumentException(strengthError))
        }

        val api = apiService
        if (!isSupabaseConfigured || api == null) {
            return SampleSandboxData.completePasswordRecovery(normalized, verificationCode, newPassword)
        }

        return runCatching {
            val verifyResp = api.verifyPhoneRecoveryOtp(
                PhoneRecoveryVerifyRequest(phone = normalized, token = verificationCode.trim(), type = "sms")
            )
            val verifiedBody = verifyResp.body()
            if (!verifyResp.isSuccessful || verifiedBody == null) {
                error("Invalid or expired verification code.")
            }
            val updateResp = api.updateUserPassword(
                bearerToken = "Bearer ${verifiedBody.accessToken}",
                request = UpdateUserPasswordRequest(password = newPassword),
            )
            if (!updateResp.isSuccessful) {
                error("Verification succeeded, but updating password failed.")
            }
            runCatching { api.signOut("Bearer ${verifiedBody.accessToken}") }
            rateLimiter.recordSuccess(normalized)
        }
    }

    suspend fun syncLocalSessionDisplayName(newPrincipalName: String) {
        sessionPreferences.updateSessionFullName(newPrincipalName.trim())
    }

    suspend fun signOut(session: UserSession?) {
        val api = apiService
        if (session != null && !session.isSandbox && api != null) {
            runCatching { api.signOut("Bearer ${session.accessToken}") }
        }
        sessionPreferences.clearSession()
    }

    suspend fun loadDashboard(session: UserSession): DashboardUiState {
        val api = apiService
        if (session.isSandbox || !isSupabaseConfigured || api == null) {
            return when (session.role) {
                UserRole.MANAGEMENT -> DashboardUiState.ManagementReady(SampleSandboxData.managementDashboard())
                UserRole.TEACHER -> DashboardUiState.TeacherReady(
                    SampleSandboxData.teacherDashboard(session.email.ifBlank { session.mobileNumber })
                )
                UserRole.PARENT -> DashboardUiState.ParentReady(
                    SampleSandboxData.parentDashboard(session.mobileNumber.ifBlank { session.email })
                )
            }
        }

        val bearer = "Bearer ${session.accessToken}"
        return try {
            val announcements = api.getAnnouncements(bearer).body().orEmpty().map {
                AnnouncementSummary(
                    id = it.id,
                    title = it.title,
                    body = it.body,
                    targetRole = it.targetRole,
                    publishedLabel = it.publishedAt?.take(10) ?: "Recent",
                )
            }

            when (session.role) {
                UserRole.MANAGEMENT -> loadManagementFromSupabase(api, bearer, announcements)
                UserRole.TEACHER -> loadTeacherFromSupabase(api, bearer, session, announcements)
                UserRole.PARENT -> loadParentFromSupabase(api, bearer, announcements)
            }
        } catch (e: Exception) {
            DashboardUiState.Error(
                "Failed to load live Supabase dashboard data: ${e.localizedMessage ?: "Unknown error"}"
            )
        }
    }

    private suspend fun loadManagementFromSupabase(
        api: SupabaseApiService,
        bearer: String,
        announcements: List<AnnouncementSummary>,
    ): DashboardUiState {
        val schoolResp = api.getSchoolSettings(bearer)
        val settingsRow = schoolResp.body()?.firstOrNull()
        val schoolName = settingsRow?.schoolName ?: "Ideal English Medium High School"
        val principalName = settingsRow?.principalName?.takeIf { it.isNotBlank() }
            ?: Phase5And6SandboxStore.getSchoolSettings().principalName
        val currency = settingsRow?.currencySymbol ?: "₹"

        val yearResp = api.getActiveAcademicYears(bearer)
        val academicYearLabel = yearResp.body()?.firstOrNull()?.name ?: "Not Set (Configure)"

        val studentsCount = extractContentRangeTotal(api.getStudentsCount(bearer).headers())
        val teachersCount = extractContentRangeTotal(api.getTeachersCount(bearer).headers())
        val classesCount = extractContentRangeTotal(api.getClassesCount(bearer).headers())

        val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val attendanceRows = api.getAttendanceByDate(bearer, "eq.$todayIso").body().orEmpty()
        val attendancePercent = if (attendanceRows.isEmpty()) {
            "No entries today"
        } else {
            val present = attendanceRows.count { it.status == "present" || it.status == "late" }
            String.format(Locale.US, "%.1f%%", (present * 100.0) / attendanceRows.size)
        }

        val feeRows = api.getFeeAccounts(bearer).body().orEmpty()
        val collected = feeRows.sumOf { it.paidInr }
        val pending = feeRows.sumOf { (it.totalFeeInr - it.discountInr - it.paidInr).coerceAtLeast(0.0) }
        val inrFormat = NumberFormat.getNumberInstance(Locale("en", "IN"))

        val activities = api.getRecentAuditLogs(bearer).body().orEmpty().map {
            ActivityLogSummary(
                id = it.id,
                action = it.action,
                entityType = it.entityType,
                timestampLabel = it.createdAt?.take(16)?.replace('T', ' ') ?: "",
            )
        }

        return DashboardUiState.ManagementReady(
            ManagementDashboardData(
                schoolName = schoolName,
                principalName = principalName,
                academicYearLabel = academicYearLabel,
                totalStudents = studentsCount,
                totalTeachers = teachersCount,
                totalClasses = classesCount,
                todayAttendancePercent = attendancePercent,
                feesCollectedInr = "$currency${inrFormat.format(collected.toLong())}",
                pendingFeesInr = "$currency${inrFormat.format(pending.toLong())}",
                recentAdmissionsCount = studentsCount,
                recentActivities = activities,
                announcements = announcements,
            )
        )
    }

    private suspend fun loadTeacherFromSupabase(
        api: SupabaseApiService,
        bearer: String,
        session: UserSession,
        announcements: List<AnnouncementSummary>,
    ): DashboardUiState {
        val teacher = api.getTeacherByProfile(bearer, "eq.${session.userId}").body()?.firstOrNull()
        val assignments = if (teacher != null) {
            api.getTeacherAssignments(bearer, "eq.${teacher.id}").body().orEmpty()
        } else {
            emptyList()
        }

        val assignedClasses = assignments.map {
            AssignedClassSummary(
                id = it.id,
                className = it.classInfo?.name ?: "Class",
                sectionName = it.sectionInfo?.name ?: "-",
                subjectName = it.subjectInfo?.name ?: "Subject",
                studentCount = 0,
                isClassTeacher = it.isClassTeacher,
            )
        }

        return DashboardUiState.TeacherReady(
            TeacherDashboardData(
                teacherCode = teacher?.teacherCode ?: "Unlinked",
                qualification = teacher?.qualification ?: "Staff",
                assignedClasses = assignedClasses,
                assignedStudentsCount = 0,
                pendingHomeworkToReview = 0,
                upcomingPeriodsToday = 0,
                announcements = announcements,
            )
        )
    }

    private suspend fun loadParentFromSupabase(
        api: SupabaseApiService,
        bearer: String,
        announcements: List<AnnouncementSummary>,
    ): DashboardUiState {
        val links = api.getParentChildren(bearer).body().orEmpty()
        val children = links.mapNotNull { link ->
            val s = link.student ?: return@mapNotNull null
            LinkedChildSummary(
                id = s.id,
                admissionNumber = s.admissionNumber,
                fullName = s.fullName,
                className = s.classInfo?.name ?: "-",
                sectionName = s.sectionInfo?.name ?: "-",
                attendancePercent = "--",
                pendingFeeInr = "₹0",
            )
        }
        val unreadCount = extractContentRangeTotal(api.getUnreadNotificationsCount(bearer).headers())
        return DashboardUiState.ParentReady(
            ParentDashboardData(
                linkedChildren = children,
                unreadNotificationsCount = unreadCount,
                announcements = announcements,
            )
        )
    }

    private fun extractContentRangeTotal(headers: Headers): Int {
        val range = headers["Content-Range"] ?: return 0
        val totalStr = range.substringAfter('/', missingDelimiterValue = "0")
        return totalStr.toIntOrNull() ?: 0
    }
}
