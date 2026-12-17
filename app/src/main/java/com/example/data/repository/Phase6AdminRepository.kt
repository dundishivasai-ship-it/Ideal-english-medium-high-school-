package com.example.data.repository

import com.example.core.config.SupabaseConfig
import com.example.data.remote.AnnouncementInsertDto
import com.example.data.remote.GradeBandDto
import com.example.data.remote.PrincipalNamePatchDto
import com.example.data.remote.ProfileActivePatchDto
import com.example.data.remote.SchoolSettingsUpdateDto
import com.example.data.remote.SupabaseApiService
import com.example.data.remote.SupabaseClientFactory
import com.example.data.remote.SupabasePhase5And6Api
import com.example.data.remote.SupabasePhase5And6ClientFactory
import com.example.data.remote.TimetableInsertDto
import com.example.data.remote.UserRoleUpdateDto
import com.example.data.sandbox.Phase5And6SandboxStore
import com.example.domain.model.ActivityLogSummary
import com.example.domain.model.AdminReportsState
import com.example.domain.model.AnnouncementSummary
import com.example.domain.model.GradeBand
import com.example.domain.model.NewUserAccountDraft
import com.example.domain.model.SchoolSettingsConfig
import com.example.domain.model.TimetableSlotItem
import com.example.domain.model.UserPermissionRecord
import com.example.domain.model.UserRole
import com.example.domain.model.UserSession

class Phase6AdminRepository(
    private val api: SupabasePhase5And6Api? = SupabasePhase5And6ClientFactory.create(),
    private val coreApi: SupabaseApiService? = SupabaseClientFactory.create(),
) {

    private fun isLive(session: UserSession): Boolean =
        !session.isSandbox && SupabaseConfig.isConfigured && api != null && coreApi != null

    suspend fun loadAdminState(session: UserSession): Result<AdminReportsState> {
        val liveApi = api
        val liveCore = coreApi
        if (!isLive(session) || liveApi == null || liveCore == null) {
            return Result.success(
                AdminReportsState(
                    schoolSettings = Phase5And6SandboxStore.getSchoolSettings(),
                    announcements = Phase5And6SandboxStore.listAnnouncements(),
                    auditLogs = Phase5And6SandboxStore.listAuditLogs(),
                    permissions = Phase5And6SandboxStore.listPermissions(),
                    timetables = Phase5And6SandboxStore.listTimetable(),
                    securityChecks = Phase5And6SandboxStore.buildSecurityChecks(session.isSandbox),
                )
            )
        }

        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val settingsDto = liveApi.getFullSchoolSettings(bearer).body()?.firstOrNull()
            val settings = settingsDto?.let {
                SchoolSettingsConfig(
                    id = it.id,
                    schoolName = it.schoolName,
                    principalName = it.principalName?.takeIf { n -> n.isNotBlank() } ?: "Dr. Ananya Rao",
                    medium = it.medium,
                    currencyCode = it.currencyCode,
                    currencySymbol = it.currencySymbol,
                    address = it.address.orEmpty(),
                    phone = it.phone.orEmpty(),
                    email = it.email.orEmpty(),
                    gradeScale = it.gradeScaleConfig.map { g -> GradeBand(g.label, g.minPercentage) },
                )
            }

            val announcements = liveCore.getAnnouncements(bearer, limit = 30).body().orEmpty().map {
                AnnouncementSummary(
                    id = it.id,
                    title = it.title,
                    body = it.body,
                    targetRole = it.targetRole,
                    publishedLabel = it.publishedAt?.take(10) ?: "Recent",
                )
            }

            val auditLogs = liveCore.getRecentAuditLogs(bearer, limit = 30).body().orEmpty().map {
                ActivityLogSummary(
                    id = it.id,
                    action = it.action,
                    entityType = it.entityType,
                    timestampLabel = it.createdAt?.take(16)?.replace('T', ' ') ?: "Recent",
                )
            }

            val permissions = liveApi.listUserRolesWithProfiles(bearer).body().orEmpty().mapNotNull {
                val role = UserRole.fromDb(it.role) ?: return@mapNotNull null
                UserPermissionRecord(
                    roleId = it.id,
                    userId = it.userId,
                    fullName = it.profile?.fullName ?: "User ${it.userId.take(6)}",
                    email = it.profile?.email.orEmpty(),
                    mobileNumber = it.profile?.phone.orEmpty(),
                    role = role,
                    isActive = it.profile?.isActive ?: true,
                )
            }

            val timetables = liveApi.listAllTimetables(bearer).body().orEmpty().map {
                TimetableSlotItem(
                    id = it.id,
                    dayOfWeek = it.dayOfWeek,
                    periodNumber = it.periodNumber,
                    startTime = it.startTime.take(5),
                    endTime = it.endTime.take(5),
                    className = it.classInfo?.name.orEmpty(),
                    sectionName = it.sectionInfo?.name.orEmpty(),
                    subjectName = it.subjectInfo?.name.orEmpty(),
                    teacherName = it.teacherInfo?.fullName.orEmpty(),
                )
            }

            AdminReportsState(
                schoolSettings = settings,
                announcements = announcements,
                auditLogs = auditLogs,
                permissions = permissions,
                timetables = timetables,
                securityChecks = Phase5And6SandboxStore.buildSecurityChecks(session.isSandbox),
            )
        }
    }

    suspend fun saveSchoolSettings(session: UserSession, config: SchoolSettingsConfig): Result<Unit> {
        if (config.schoolName.isBlank()) return Result.failure(IllegalArgumentException("School name is required."))
        if (config.principalName.isBlank()) return Result.failure(IllegalArgumentException("Principal name is required."))
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase5And6SandboxStore.updateSchoolSettings(config)
            return Result.success(Unit)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val resp = liveApi.updateSchoolSettings(
                bearer,
                "eq.${config.id}",
                SchoolSettingsUpdateDto(
                    schoolName = config.schoolName.trim(),
                    principalName = config.principalName.trim(),
                    address = config.address.trim().ifBlank { null },
                    phone = config.phone.trim().ifBlank { null },
                    email = config.email.trim().ifBlank { null },
                    gradeScaleConfig = config.gradeScale.map { GradeBandDto(it.label, it.minPercentage) },
                ),
            )
            if (!resp.isSuccessful) error("Failed to update school settings.")
            Phase5And6SandboxStore.updatePrincipalName(config.principalName.trim())
        }
    }

    suspend fun updatePrincipalName(
        session: UserSession,
        settingsId: String?,
        newPrincipalName: String,
    ): Result<String> {
        val clean = newPrincipalName.trim()
        if (clean.length < 2) {
            return Result.failure(IllegalArgumentException("Enter a valid Principal name (at least 2 characters)."))
        }
        val liveApi = api
        if (!isLive(session) || liveApi == null || settingsId.isNullOrBlank()) {
            return Phase5And6SandboxStore.updatePrincipalName(clean).map { it.principalName }
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val resp = liveApi.updatePrincipalName(
                bearer,
                "eq.$settingsId",
                PrincipalNamePatchDto(principalName = clean),
            )
            if (!resp.isSuccessful) error("Failed to update Principal name in Supabase.")
            Phase5And6SandboxStore.updatePrincipalName(clean)
            clean
        }
    }

    suspend fun publishAnnouncement(
        session: UserSession,
        title: String,
        body: String,
        targetRole: String,
    ): Result<Unit> {
        if (title.isBlank() || body.isBlank()) {
            return Result.failure(IllegalArgumentException("Announcement title and message are required."))
        }
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase5And6SandboxStore.addAnnouncement(title, body, targetRole)
            return Result.success(Unit)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val resp = liveApi.createAnnouncement(
                bearer,
                body = AnnouncementInsertDto(title.trim(), body.trim(), targetRole, session.userId),
            )
            if (!resp.isSuccessful) error("Unable to publish announcement.")
        }
    }

    suspend fun updateUserRole(session: UserSession, roleId: String, newRole: UserRole): Result<Unit> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase5And6SandboxStore.updatePermissionRole(roleId, newRole)
            return Result.success(Unit)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val resp = liveApi.updateUserRole(bearer, "eq.$roleId", UserRoleUpdateDto(newRole.dbValue))
            if (!resp.isSuccessful) error("Unable to update user role.")
        }
    }

    suspend fun setAccountActive(
        session: UserSession,
        roleId: String,
        userId: String,
        active: Boolean,
    ): Result<Unit> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase5And6SandboxStore.setAccountActive(roleId, active)
            return Result.success(Unit)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val resp = liveApi.updateProfileActive(bearer, "eq.$userId", ProfileActivePatchDto(active))
            if (!resp.isSuccessful) error("Unable to update user authorization status.")
        }
    }

    suspend fun createAuthorizedAccount(
        session: UserSession,
        draft: NewUserAccountDraft,
    ): Result<UserPermissionRecord> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            return Phase5And6SandboxStore.createAuthorizedAccount(draft)
        }
        return Result.failure(
            IllegalStateException(
                "Live Supabase user creation requires an authorized Admin Edge Function (service_role key stays server-side)."
            )
        )
    }

    suspend fun addTimetableSlot(
        session: UserSession,
        academicYearId: String,
        classId: String,
        className: String,
        sectionId: String,
        sectionName: String,
        subjectId: String,
        subjectName: String,
        teacherId: String,
        teacherName: String,
        dayOfWeek: Int,
        periodNumber: Int,
        startTime: String,
        endTime: String,
    ): Result<Unit> {
        if (dayOfWeek !in 1..6 || periodNumber <= 0) {
            return Result.failure(IllegalArgumentException("Day must be 1–6 (Mon–Sat) and period positive."))
        }
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase5And6SandboxStore.addTimetableSlot(
                className, sectionName, subjectName, teacherName, dayOfWeek, periodNumber, startTime, endTime
            )
            return Result.success(Unit)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val resp = liveApi.insertTimetableSlot(
                bearer,
                body = TimetableInsertDto(
                    academicYearId = academicYearId,
                    classId = classId,
                    sectionId = sectionId,
                    subjectId = subjectId,
                    teacherId = teacherId,
                    dayOfWeek = dayOfWeek,
                    periodNumber = periodNumber,
                    startTime = startTime,
                    endTime = endTime,
                ),
            )
            if (!resp.isSuccessful) error("Slot conflict or invalid time range.")
        }
    }

    suspend fun deleteTimetableSlot(session: UserSession, slotId: String): Result<Unit> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase5And6SandboxStore.deleteTimetableSlot(slotId)
            return Result.success(Unit)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val resp = liveApi.deleteTimetableSlot(bearer, "eq.$slotId")
            if (!resp.isSuccessful) error("Unable to delete timetable slot.")
        }
    }
}
