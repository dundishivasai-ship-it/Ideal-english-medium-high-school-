package com.example.data.repository

import com.example.core.config.SupabaseConfig
import com.example.data.remote.NotificationPreferencesDto
import com.example.data.remote.NotificationReadPatchDto
import com.example.data.remote.SupabaseApiService
import com.example.data.remote.SupabaseClientFactory
import com.example.data.remote.SupabasePhase4Api
import com.example.data.remote.SupabasePhase4ClientFactory
import com.example.data.sandbox.Phase4SandboxStore
import com.example.data.sandbox.SampleSandboxData
import com.example.domain.model.AnnouncementSummary
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.GenderOption
import com.example.domain.model.HomeworkItem
import com.example.domain.model.NotificationItem
import com.example.domain.model.NotificationPreferencesItem
import com.example.domain.model.ParentChildAttendanceDay
import com.example.domain.model.ParentChildAttendanceSummary
import com.example.domain.model.ParentChildProfile
import com.example.domain.model.ParentExamResult
import com.example.domain.model.ParentPortalState
import com.example.domain.model.ParentSubjectMark
import com.example.domain.model.TimetableSlotItem
import com.example.domain.model.UserSession
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class Phase4ParentRepository(
    private val api: SupabasePhase4Api? = SupabasePhase4ClientFactory.create(),
    private val coreApi: SupabaseApiService? = SupabaseClientFactory.create(),
) {

    private fun isLive(session: UserSession): Boolean =
        !session.isSandbox && SupabaseConfig.isConfigured && api != null && coreApi != null

    suspend fun loadPortal(session: UserSession, preferredChildId: String? = null): Result<ParentPortalState> {
        val liveApi = api
        val liveCore = coreApi
        if (!isLive(session) || liveApi == null || liveCore == null) {
            val identifier = session.mobileNumber.ifBlank { session.email }
            val children = Phase4SandboxStore.getLinkedChildren(identifier)
            val transferredNotices = Phase4SandboxStore.getTransferredLinkedChildrenNotices(identifier)
            val activeChild = children.firstOrNull { it.studentId == preferredChildId } ?: children.firstOrNull()
            return Result.success(
                ParentPortalState(
                    children = children,
                    transferredStudentNotices = transferredNotices,
                    selectedChildId = activeChild?.studentId.orEmpty(),
                    attendanceSummary = activeChild?.let { Phase4SandboxStore.getAttendanceSummary(it.studentId) }
                        ?: ParentChildAttendanceSummary(0, 0, 0, 0, 0, 0.0, emptyList()),
                    homeworkList = activeChild?.let { Phase4SandboxStore.getHomeworkForChild(it) }.orEmpty(),
                    examResults = activeChild?.let { Phase4SandboxStore.getExamResultsForChild(it) }.orEmpty(),
                    timetableSlots = activeChild?.let { Phase4SandboxStore.getTimetableForChild(it) }.orEmpty(),
                    notifications = Phase4SandboxStore.listNotifications(),
                    preferences = Phase4SandboxStore.getPreferences(),
                    announcements = SampleSandboxData.parentDashboard(identifier).announcements,
                )
            )
        }

        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val rawLinks = liveApi.listLinkedChildrenDetails(bearer).body().orEmpty()
            val transferredNotices = rawLinks.mapNotNull { link ->
                val s = link.student ?: return@mapNotNull null
                if (!s.isArchived) return@mapNotNull null
                "${s.fullName} [${s.admissionNumber}] — Transferred / Archived. Active portal access is restricted."
            }
            val children = rawLinks.mapNotNull { link ->
                val s = link.student ?: return@mapNotNull null
                if (s.isArchived) return@mapNotNull null
                ParentChildProfile(
                    studentId = s.id,
                    admissionNumber = s.admissionNumber,
                    fullName = s.fullName,
                    dateOfBirth = s.dateOfBirth,
                    gender = GenderOption.fromDb(s.gender),
                    classId = s.classId,
                    className = s.classInfo?.name.orEmpty(),
                    sectionId = s.sectionId,
                    sectionName = s.sectionInfo?.name.orEmpty(),
                    academicYearName = s.academicYearInfo?.name.orEmpty(),
                    address = s.address,
                    emergencyContact = s.emergencyContact,
                )
            }

            val activeChild = children.firstOrNull { it.studentId == preferredChildId } ?: children.firstOrNull()
            val (attendance, homework, results, timetable) = if (activeChild != null) {
                loadChildBundle(liveApi, bearer, activeChild)
            } else {
                ChildBundle(
                    ParentChildAttendanceSummary(0, 0, 0, 0, 0, 0.0, emptyList()),
                    emptyList(),
                    emptyList(),
                    emptyList(),
                )
            }

            val notifications = liveApi.listMyNotifications(bearer).body().orEmpty().map {
                NotificationItem(
                    id = it.id,
                    eventType = it.eventType,
                    title = it.title,
                    message = it.message,
                    isRead = it.isRead,
                    createdLabel = it.createdAt?.take(16)?.replace('T', ' ').orEmpty(),
                )
            }

            val prefsDto = liveApi.getNotificationPreferences(bearer, "eq.${session.userId}").body()?.firstOrNull()
            val prefs = if (prefsDto != null) {
                NotificationPreferencesItem(
                    inAppEnabled = prefsDto.inAppEnabled,
                    smsEnabled = prefsDto.smsEnabled,
                    whatsappEnabled = prefsDto.whatsappEnabled,
                    parentalConsentGranted = prefsDto.parentalConsentGranted,
                    consentUpdatedAt = prefsDto.consentUpdatedAt,
                )
            } else NotificationPreferencesItem()

            val announcements = liveCore.getAnnouncements(bearer).body().orEmpty().map {
                AnnouncementSummary(
                    id = it.id,
                    title = it.title,
                    body = it.body,
                    targetRole = it.targetRole,
                    publishedLabel = it.publishedAt?.take(10) ?: "Recent",
                )
            }

            ParentPortalState(
                children = children,
                transferredStudentNotices = transferredNotices,
                selectedChildId = activeChild?.studentId.orEmpty(),
                attendanceSummary = attendance,
                homeworkList = homework,
                examResults = results,
                timetableSlots = timetable,
                notifications = notifications,
                preferences = prefs,
                announcements = announcements,
            )
        }
    }

    suspend fun loadChildData(session: UserSession, child: ParentChildProfile): Result<ChildBundle> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            return Result.success(
                ChildBundle(
                    attendance = Phase4SandboxStore.getAttendanceSummary(child.studentId),
                    homework = Phase4SandboxStore.getHomeworkForChild(child),
                    results = Phase4SandboxStore.getExamResultsForChild(child),
                    timetable = Phase4SandboxStore.getTimetableForChild(child),
                )
            )
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching { loadChildBundle(liveApi, bearer, child) }
    }

    suspend fun markNotificationRead(session: UserSession, notificationId: String): Result<Unit> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase4SandboxStore.markNotificationRead(notificationId)
            return Result.success(Unit)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val resp = liveApi.markNotificationRead(bearer, "eq.$notificationId", NotificationReadPatchDto(true))
            if (!resp.isSuccessful) error("Unable to mark notification read.")
        }
    }

    suspend fun savePreferences(
        session: UserSession,
        prefs: NotificationPreferencesItem,
    ): Result<NotificationPreferencesItem> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            return Result.success(Phase4SandboxStore.savePreferences(prefs))
        }
        val bearer = "Bearer ${session.accessToken}"
        val now = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
        val effectiveSms = if (prefs.parentalConsentGranted) prefs.smsEnabled else false
        val effectiveWa = if (prefs.parentalConsentGranted) prefs.whatsappEnabled else false

        return runCatching {
            val resp = liveApi.upsertNotificationPreferences(
                bearer,
                body = NotificationPreferencesDto(
                    userId = session.userId,
                    inAppEnabled = prefs.inAppEnabled,
                    smsEnabled = effectiveSms,
                    whatsappEnabled = effectiveWa,
                    parentalConsentGranted = prefs.parentalConsentGranted,
                    consentUpdatedAt = now,
                ),
            )
            if (!resp.isSuccessful) error("Failed to save notification preferences.")
            prefs.copy(
                smsEnabled = effectiveSms,
                whatsappEnabled = effectiveWa,
                consentUpdatedAt = now,
            )
        }
    }

    data class ChildBundle(
        val attendance: ParentChildAttendanceSummary,
        val homework: List<HomeworkItem>,
        val results: List<ParentExamResult>,
        val timetable: List<TimetableSlotItem>,
    )

    private suspend fun loadChildBundle(
        liveApi: SupabasePhase4Api,
        bearer: String,
        child: ParentChildProfile,
    ): ChildBundle {
        val attRows = liveApi.getChildAttendance(bearer, "eq.${child.studentId}").body().orEmpty()
        val days = attRows.map {
            ParentChildAttendanceDay(
                id = it.id,
                date = it.attendanceDate,
                status = AttendanceStatus.fromDb(it.status),
                remarks = it.remarks.orEmpty(),
            )
        }
        val present = days.count { it.status == AttendanceStatus.PRESENT }
        val absent = days.count { it.status == AttendanceStatus.ABSENT }
        val late = days.count { it.status == AttendanceStatus.LATE }
        val leave = days.count { it.status == AttendanceStatus.LEAVE }
        val pct = if (days.isEmpty()) 0.0 else ((present + late) * 100.0) / days.size
        val attendance = ParentChildAttendanceSummary(days.size, present, absent, late, leave, pct, days)

        val homework = liveApi.getSectionHomework(bearer, "eq.${child.sectionId}").body().orEmpty().map {
            HomeworkItem(
                id = it.id,
                teacherId = it.teacherId,
                academicYearId = it.academicYearId,
                classId = it.classId,
                className = it.classInfo?.name ?: child.className,
                sectionId = it.sectionId,
                sectionName = it.sectionInfo?.name ?: child.sectionName,
                subjectId = it.subjectId,
                subjectName = it.subjectInfo?.name.orEmpty(),
                title = it.title,
                description = it.description,
                dueDate = it.dueDate,
                attachmentUrl = it.attachmentUrl,
                createdDateLabel = it.createdAt?.take(10).orEmpty(),
            )
        }

        val exams = liveApi.listExaminations(bearer).body().orEmpty()
        val examSubjects = liveApi.listClassExamSubjects(bearer, "eq.${child.classId}").body().orEmpty()
        val studentMarks = liveApi.getStudentMarks(bearer, "eq.${child.studentId}").body().orEmpty()
            .associateBy { it.examSubjectId }

        val results = exams.mapNotNull { exam ->
            val subjects = examSubjects.filter { it.examinationId == exam.id }
            if (subjects.isEmpty()) return@mapNotNull null

            val subjectMarks = subjects.map { es ->
                val mrk = studentMarks[es.id]
                ParentSubjectMark(
                    subjectName = es.subjectInfo?.name ?: "Subject",
                    maxMarks = es.maxMarks,
                    passingMarks = es.passingMarks,
                    obtainedMarks = mrk?.obtainedMarks,
                    isAbsent = mrk?.isAbsent ?: false,
                    grade = mrk?.grade,
                    remarks = mrk?.remarks.orEmpty(),
                )
            }
            val totalObt = subjectMarks.sumOf { it.obtainedMarks ?: 0.0 }
            val totalMax = subjectMarks.sumOf { it.maxMarks }
            val overallPct = if (totalMax > 0) (totalObt * 100.0) / totalMax else 0.0

            ParentExamResult(
                examinationId = exam.id,
                examinationName = exam.name,
                examDatesLabel = "${exam.startDate} to ${exam.endDate}",
                isResultApproved = exam.isResultApproved,
                subjectMarks = subjectMarks,
                totalObtained = totalObt,
                totalMax = totalMax,
                overallPercentage = overallPct,
            )
        }

        val timetable = liveApi.getSectionTimetable(bearer, "eq.${child.sectionId}").body().orEmpty().map {
            TimetableSlotItem(
                id = it.id,
                dayOfWeek = it.dayOfWeek,
                periodNumber = it.periodNumber,
                startTime = it.startTime.take(5),
                endTime = it.endTime.take(5),
                className = it.classInfo?.name ?: child.className,
                sectionName = it.sectionInfo?.name ?: child.sectionName,
                subjectName = it.subjectInfo?.name.orEmpty(),
                teacherName = it.teacherInfo?.fullName.orEmpty(),
            )
        }

        return ChildBundle(attendance, homework, results, timetable)
    }
}
