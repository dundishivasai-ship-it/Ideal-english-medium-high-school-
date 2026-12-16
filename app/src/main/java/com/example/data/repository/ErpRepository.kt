package com.example.data.repository

import com.example.core.config.SupabaseConfig
import com.example.data.local.SessionPreferences
import com.example.data.remote.PasswordSignInRequest
import com.example.data.remote.SupabaseApiService
import com.example.data.remote.SupabaseClientFactory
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

class ErpRepository(
    private val sessionPreferences: SessionPreferences,
    private val apiService: SupabaseApiService? = SupabaseClientFactory.create(),
) {
    val sessionFlow: Flow<UserSession?> = sessionPreferences.sessionFlow

    val isSupabaseConfigured: Boolean
        get() = SupabaseConfig.isConfigured && apiService != null

    suspend fun signIn(email: String, password: String): AuthResult {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || password.isBlank()) {
            return AuthResult.Error("Please enter both email address and password.")
        }

        val api = apiService
        if (!isSupabaseConfigured || api == null) {
            val sandboxSession = SampleSandboxData.authenticate(cleanEmail, password)
                ?: return AuthResult.Error(
                    "Supabase credentials are not configured. Use one of the Sample Sandbox accounts below to preview Phase 1."
                )
            sessionPreferences.saveSession(sandboxSession)
            return AuthResult.Success(sandboxSession)
        }

        return try {
            val authResponse = api.signInWithPassword(PasswordSignInRequest(cleanEmail, password))
            if (!authResponse.isSuccessful || authResponse.body() == null) {
                return AuthResult.Error("Invalid email or password. Please verify your school credentials.")
            }

            val authBody = authResponse.body()!!
            val bearer = "Bearer ${authBody.accessToken}"
            val userId = authBody.user.id

            val rolesResp = api.getUserRoles(bearerToken = bearer, userIdFilter = "eq.$userId")
            val roleDto = rolesResp.body()?.firstOrNull()
            val role = UserRole.fromDb(roleDto?.role)
                ?: return AuthResult.Error(
                    "Your account does not have an assigned ERP role yet. Contact school management."
                )

            val profileResp = api.getProfile(bearerToken = bearer, idFilter = "eq.$userId")
            val profile = profileResp.body()?.firstOrNull()
            if (profile != null && !profile.isActive) {
                return AuthResult.Error("This account is currently inactive. Contact school management.")
            }

            val session = UserSession(
                userId = userId,
                email = authBody.user.email ?: cleanEmail,
                fullName = profile?.fullName ?: cleanEmail,
                role = role,
                accessToken = authBody.accessToken,
                isSandbox = false,
            )
            sessionPreferences.saveSession(session)
            AuthResult.Success(session)
        } catch (e: Exception) {
            AuthResult.Error("Unable to reach Supabase authentication service: ${e.localizedMessage ?: "Network error"}")
        }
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
                UserRole.TEACHER -> DashboardUiState.TeacherReady(SampleSandboxData.teacherDashboard())
                UserRole.PARENT -> DashboardUiState.ParentReady(SampleSandboxData.parentDashboard())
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
        val schoolName = schoolResp.body()?.firstOrNull()?.schoolName ?: "Ideal English Medium High School"
        val currency = schoolResp.body()?.firstOrNull()?.currencySymbol ?: "₹"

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
