package com.example.data.repository

import com.example.core.config.SupabaseConfig
import com.example.data.remote.AttendanceCorrectionDto
import com.example.data.remote.AttendanceUpsertDto
import com.example.data.remote.HomeworkUpsertDto
import com.example.data.remote.MarkUpsertDto
import com.example.data.remote.SupabaseApiService
import com.example.data.remote.SupabaseClientFactory
import com.example.data.remote.SupabasePhase3Api
import com.example.data.remote.SupabasePhase3ClientFactory
import com.example.data.sandbox.Phase3SandboxStore
import com.example.domain.model.AttendanceCorrectionEntry
import com.example.domain.model.AttendanceRosterItem
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.ClassPerformanceSummary
import com.example.domain.model.ExamSubjectItem
import com.example.domain.model.ExaminationItem
import com.example.domain.model.GradeBand
import com.example.domain.model.HomeworkDraft
import com.example.domain.model.HomeworkItem
import com.example.domain.model.StudentAttendanceHistoryItem
import com.example.domain.model.StudentAttendanceStats
import com.example.domain.model.StudentMarkEntry
import com.example.domain.model.TeacherPortalState
import com.example.domain.model.TeacherScopedAssignment
import com.example.domain.model.UserSession
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class Phase3TeacherRepository(
    private val api: SupabasePhase3Api? = SupabasePhase3ClientFactory.create(),
    private val coreApi: SupabaseApiService? = SupabaseClientFactory.create(),
) {

    private fun isLive(session: UserSession): Boolean =
        !session.isSandbox && SupabaseConfig.isConfigured && api != null && coreApi != null

    suspend fun loadInitialPortal(session: UserSession, date: String): Result<TeacherPortalState> {
        val liveApi = api
        val liveCore = coreApi
        if (!isLive(session) || liveApi == null || liveCore == null) {
            val identifier = session.mobileNumber.ifBlank { session.email }
            val (teacherId, assignments) = Phase3SandboxStore.getTeacherAssignments(identifier)
            val students = Phase3SandboxStore.getScopedStudents(assignments)
            val firstSection = assignments.firstOrNull()?.sectionId.orEmpty()
            val roster = if (firstSection.isNotBlank()) {
                Phase3SandboxStore.loadAttendanceRoster(firstSection, date)
            } else emptyList()
            val stats = if (firstSection.isNotBlank()) {
                Phase3SandboxStore.getSectionAttendanceStats(firstSection)
            } else emptyList()
            val homework = Phase3SandboxStore.listHomework(teacherId)
            val exams = Phase3SandboxStore.listExaminations()
            val allowedClassIds = assignments.map { it.classId }.toSet()
            val examSubs = exams.firstOrNull()?.let {
                Phase3SandboxStore.listExamSubjects(it.id, allowedClassIds)
            }.orEmpty()
            val allowedSectionIds = assignments.map { it.sectionId }.toSet()
            val markEntries = examSubs.firstOrNull()?.let {
                Phase3SandboxStore.loadMarkEntries(it, allowedSectionIds)
            }.orEmpty()

            return Result.success(
                TeacherPortalState(
                    teacherId = teacherId,
                    assignments = assignments,
                    sectionStudents = students,
                    attendanceDate = date,
                    attendanceRoster = roster,
                    studentAttendanceStats = stats,
                    homeworkList = homework,
                    examinations = exams,
                    examSubjects = examSubs,
                    markEntries = markEntries,
                    gradeBands = Phase3SandboxStore.getGradeBands(),
                )
            )
        }

        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val teacher = liveCore.getTeacherByProfile(bearer, "eq.${session.userId}").body()?.firstOrNull()
                ?: error("No teacher profile linked to this account.")
            val assignments = liveApi.getAssignmentsForTeacher(bearer, "eq.${teacher.id}").body().orEmpty().map {
                TeacherScopedAssignment(
                    id = it.id,
                    teacherId = it.teacherId,
                    academicYearId = it.academicYearId,
                    classId = it.classId,
                    className = it.classInfo?.name.orEmpty(),
                    sectionId = it.sectionId,
                    sectionName = it.sectionInfo?.name.orEmpty(),
                    subjectId = it.subjectId,
                    subjectName = it.subjectInfo?.name.orEmpty(),
                    isClassTeacher = it.isClassTeacher,
                )
            }

            val sectionIds = assignments.map { it.sectionId }.distinct()
            val students = if (sectionIds.isEmpty()) {
                emptyList()
            } else {
                val inExpr = "in.(${sectionIds.joinToString(",")})"
                liveApi.getStudentsForSections(bearer, inExpr).body().orEmpty().map {
                    com.example.domain.model.TeacherScopedStudent(
                        id = it.id,
                        admissionNumber = it.admissionNumber,
                        fullName = it.fullName,
                        classId = it.classId,
                        sectionId = it.sectionId,
                    )
                }
            }

            val firstSection = sectionIds.firstOrNull()
            val roster = if (firstSection != null) {
                loadAttendanceRosterInternal(liveApi, bearer, firstSection, date, students)
            } else emptyList()
            val stats = if (firstSection != null) {
                loadSectionStatsInternal(liveApi, bearer, firstSection, students)
            } else emptyList()

            val homework = liveApi.listTeacherHomework(bearer, "eq.${teacher.id}").body().orEmpty().map {
                HomeworkItem(
                    id = it.id,
                    teacherId = it.teacherId,
                    academicYearId = it.academicYearId,
                    classId = it.classId,
                    className = it.classInfo?.name.orEmpty(),
                    sectionId = it.sectionId,
                    sectionName = it.sectionInfo?.name.orEmpty(),
                    subjectId = it.subjectId,
                    subjectName = it.subjectInfo?.name.orEmpty(),
                    title = it.title,
                    description = it.description,
                    dueDate = it.dueDate,
                    attachmentUrl = it.attachmentUrl,
                    createdDateLabel = it.createdAt?.take(10).orEmpty(),
                )
            }

            val exams = liveApi.listExaminations(bearer).body().orEmpty().map {
                ExaminationItem(it.id, it.academicYearId, it.name, it.startDate, it.endDate, it.isResultApproved)
            }
            val allowedClassIds = assignments.map { it.classId }.toSet()
            val examSubs = exams.firstOrNull()?.let { ex ->
                liveApi.listExamSubjects(bearer, "eq.${ex.id}").body().orEmpty()
                    .filter { it.classId in allowedClassIds }
                    .map {
                        ExamSubjectItem(
                            id = it.id,
                            examinationId = it.examinationId,
                            classId = it.classId,
                            className = it.classInfo?.name.orEmpty(),
                            subjectId = it.subjectId,
                            subjectName = it.subjectInfo?.name.orEmpty(),
                            examDate = it.examDate.orEmpty(),
                            maxMarks = it.maxMarks,
                            passingMarks = it.passingMarks,
                        )
                    }
            }.orEmpty()

            val gradeBands = liveApi.getGradeScaleConfig(bearer).body()?.firstOrNull()
                ?.gradeScaleConfig.orEmpty().map { GradeBand(it.label, it.minPercentage) }

            val markEntries = examSubs.firstOrNull()?.let { es ->
                loadMarksInternal(liveApi, bearer, es, students, sectionIds.toSet())
            }.orEmpty()

            TeacherPortalState(
                teacherId = teacher.id,
                assignments = assignments,
                sectionStudents = students,
                attendanceDate = date,
                attendanceRoster = roster,
                studentAttendanceStats = stats,
                homeworkList = homework,
                examinations = exams,
                examSubjects = examSubs,
                markEntries = markEntries,
                gradeBands = gradeBands,
            )
        }
    }

    suspend fun loadAttendanceForSection(
        session: UserSession,
        sectionId: String,
        date: String,
        allStudents: List<com.example.domain.model.TeacherScopedStudent>,
    ): Result<Pair<List<AttendanceRosterItem>, List<StudentAttendanceStats>>> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            return Result.success(
                Phase3SandboxStore.loadAttendanceRoster(sectionId, date) to
                    Phase3SandboxStore.getSectionAttendanceStats(sectionId)
            )
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val roster = loadAttendanceRosterInternal(liveApi, bearer, sectionId, date, allStudents)
            val stats = loadSectionStatsInternal(liveApi, bearer, sectionId, allStudents)
            roster to stats
        }
    }

    suspend fun saveAttendance(
        session: UserSession,
        assignment: TeacherScopedAssignment,
        date: String,
        entries: List<AttendanceRosterItem>,
        correctionReason: String,
    ): Result<Unit> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase3SandboxStore.saveAttendance(assignment.sectionId, assignment.academicYearId, date, entries, correctionReason)
            return Result.success(Unit)
        }
        val bearer = "Bearer ${session.accessToken}"
        val now = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
        return runCatching {
            val payload = entries.map { entry ->
                val history = if (entry.savedStatus != null && entry.savedStatus != entry.status) {
                    entry.correctionHistory + AttendanceCorrectionEntry(
                        previousStatus = entry.savedStatus.dbValue,
                        newStatus = entry.status.dbValue,
                        reason = correctionReason.ifBlank { "Updated by teacher" },
                        updatedAt = now,
                    )
                } else {
                    entry.correctionHistory
                }
                AttendanceUpsertDto(
                    studentId = entry.studentId,
                    sectionId = assignment.sectionId,
                    academicYearId = assignment.academicYearId,
                    attendanceDate = date,
                    status = entry.status.dbValue,
                    markedBy = session.userId,
                    remarks = entry.remarks.ifBlank { null },
                    correctionHistory = history.map {
                        AttendanceCorrectionDto(it.previousStatus, it.newStatus, it.reason, it.updatedAt)
                    },
                )
            }
            val resp = liveApi.upsertAttendance(bearer, body = payload)
            if (!resp.isSuccessful) error("Failed to save attendance.")
        }
    }

    suspend fun loadStudentAttendanceHistory(
        session: UserSession,
        sectionId: String,
        studentId: String,
    ): Result<List<StudentAttendanceHistoryItem>> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            return Result.success(Phase3SandboxStore.getStudentAttendanceHistory(studentId))
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            liveApi.getAttendanceBySection(bearer, "eq.$sectionId").body().orEmpty()
                .filter { it.studentId == studentId }
                .map {
                    StudentAttendanceHistoryItem(
                        id = it.id,
                        date = it.attendanceDate,
                        status = AttendanceStatus.fromDb(it.status),
                        remarks = it.remarks.orEmpty(),
                        correctionsCount = it.correctionHistory.size,
                    )
                }
        }
    }

    suspend fun saveHomework(
        session: UserSession,
        teacherId: String,
        assignment: TeacherScopedAssignment,
        draft: HomeworkDraft,
    ): Result<Unit> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase3SandboxStore.saveHomework(teacherId, assignment, draft)
            return Result.success(Unit)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val payload = HomeworkUpsertDto(
                teacherId = teacherId,
                academicYearId = assignment.academicYearId,
                classId = assignment.classId,
                sectionId = assignment.sectionId,
                subjectId = assignment.subjectId,
                title = draft.title.trim(),
                description = draft.description.trim(),
                dueDate = draft.dueDate.trim(),
                attachmentUrl = draft.attachmentUrl,
            )
            val resp = if (draft.id == null) {
                liveApi.createHomework(bearer, body = payload)
            } else {
                liveApi.updateHomework(bearer, idFilter = "eq.${draft.id}", body = payload)
            }
            if (!resp.isSuccessful) error("Failed to save homework.")
        }
    }

    suspend fun deleteHomework(session: UserSession, homeworkId: String): Result<Unit> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase3SandboxStore.deleteHomework(homeworkId)
            return Result.success(Unit)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val resp = liveApi.deleteHomework(bearer, "eq.$homeworkId")
            if (!resp.isSuccessful) error("Failed to delete homework.")
        }
    }

    suspend fun loadMarksForExamSubject(
        session: UserSession,
        examSubject: ExamSubjectItem,
        students: List<com.example.domain.model.TeacherScopedStudent>,
        allowedSectionIds: Set<String>,
    ): Result<List<StudentMarkEntry>> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            return Result.success(Phase3SandboxStore.loadMarkEntries(examSubject, allowedSectionIds))
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            loadMarksInternal(liveApi, bearer, examSubject, students, allowedSectionIds)
        }
    }

    suspend fun saveMarks(
        session: UserSession,
        examSubject: ExamSubjectItem,
        entries: List<StudentMarkEntry>,
        gradeBands: List<GradeBand>,
    ): Result<Unit> {
        // Validate mark bounds before sending
        entries.forEach { entry ->
            if (!entry.isAbsent && entry.obtainedMarksText.isNotBlank()) {
                val value = entry.obtainedMarksText.toDoubleOrNull()
                    ?: return Result.failure(IllegalArgumentException("Invalid numeric marks for ${entry.studentName}."))
                if (value < 0.0 || value > examSubject.maxMarks) {
                    return Result.failure(
                        IllegalArgumentException("Marks for ${entry.studentName} must be between 0 and ${examSubject.maxMarks.toInt()}.")
                    )
                }
            }
        }

        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase3SandboxStore.saveMarks(examSubject, entries)
            return Result.success(Unit)
        }

        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val payload = entries.map { entry ->
                val obtained = if (entry.isAbsent) null else entry.obtainedMarksText.toDoubleOrNull()
                val pct = if (obtained != null && examSubject.maxMarks > 0) (obtained * 100.0) / examSubject.maxMarks else null
                val grade = Phase3SandboxStore.calculateGrade(pct, gradeBands)
                MarkUpsertDto(
                    examSubjectId = examSubject.id,
                    studentId = entry.studentId,
                    obtainedMarks = obtained,
                    isAbsent = entry.isAbsent,
                    grade = grade,
                    remarks = entry.remarks.ifBlank { null },
                    enteredBy = session.userId,
                )
            }
            val resp = liveApi.upsertMarks(bearer, body = payload)
            if (!resp.isSuccessful) error("Failed to save examination marks.")
        }
    }

    fun computePerformanceSummary(
        examSubject: ExamSubjectItem,
        entries: List<StudentMarkEntry>,
    ): ClassPerformanceSummary {
        val absentCount = entries.count { it.isAbsent }
        val scored = entries.mapNotNull { if (it.isAbsent) null else it.obtainedMarksText.toDoubleOrNull() }
        val avgPct = if (scored.isEmpty() || examSubject.maxMarks <= 0.0) {
            0.0
        } else {
            (scored.average() * 100.0) / examSubject.maxMarks
        }
        val highest = scored.maxOrNull() ?: 0.0
        val passed = scored.count { it >= examSubject.passingMarks }
        return ClassPerformanceSummary(
            totalStudents = entries.size,
            enteredCount = scored.size + absentCount,
            absentCount = absentCount,
            averagePercentage = avgPct,
            highestMarks = highest,
            passedCount = passed,
        )
    }

    private suspend fun loadAttendanceRosterInternal(
        liveApi: SupabasePhase3Api,
        bearer: String,
        sectionId: String,
        date: String,
        students: List<com.example.domain.model.TeacherScopedStudent>,
    ): List<AttendanceRosterItem> {
        val sectionStudents = students.filter { it.sectionId == sectionId }
        val records = liveApi.getAttendanceBySectionAndDate(bearer, "eq.$sectionId", "eq.$date").body().orEmpty()
        return sectionStudents.map { stu ->
            val rec = records.firstOrNull { it.studentId == stu.id }
            val status = AttendanceStatus.fromDb(rec?.status)
            AttendanceRosterItem(
                studentId = stu.id,
                admissionNumber = stu.admissionNumber,
                studentName = stu.fullName,
                existingRecordId = rec?.id,
                status = status,
                savedStatus = rec?.let { AttendanceStatus.fromDb(it.status) },
                remarks = rec?.remarks.orEmpty(),
                correctionHistory = rec?.correctionHistory.orEmpty().map {
                    AttendanceCorrectionEntry(it.previousStatus, it.newStatus, it.reason, it.updatedAt)
                },
            )
        }
    }

    private suspend fun loadSectionStatsInternal(
        liveApi: SupabasePhase3Api,
        bearer: String,
        sectionId: String,
        students: List<com.example.domain.model.TeacherScopedStudent>,
    ): List<StudentAttendanceStats> {
        val sectionStudents = students.filter { it.sectionId == sectionId }
        val all = liveApi.getAttendanceBySection(bearer, "eq.$sectionId").body().orEmpty()
        return sectionStudents.map { stu ->
            val recs = all.filter { it.studentId == stu.id }
            val present = recs.count { it.status == "present" || it.status == "late" }
            val pct = if (recs.isEmpty()) 0.0 else (present * 100.0) / recs.size
            StudentAttendanceStats(stu.id, stu.fullName, stu.admissionNumber, recs.size, present, pct)
        }
    }

    private suspend fun loadMarksInternal(
        liveApi: SupabasePhase3Api,
        bearer: String,
        examSubject: ExamSubjectItem,
        students: List<com.example.domain.model.TeacherScopedStudent>,
        allowedSectionIds: Set<String>,
    ): List<StudentMarkEntry> {
        val eligible = students.filter { it.classId == examSubject.classId && it.sectionId in allowedSectionIds }
        val existingMarks = liveApi.listMarksForExamSubject(bearer, "eq.${examSubject.id}").body().orEmpty()
        return eligible.map { stu ->
            val mrk = existingMarks.firstOrNull { it.studentId == stu.id }
            StudentMarkEntry(
                id = mrk?.id,
                examSubjectId = examSubject.id,
                studentId = stu.id,
                admissionNumber = stu.admissionNumber,
                studentName = stu.fullName,
                obtainedMarksText = mrk?.obtainedMarks?.let {
                    if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
                }.orEmpty(),
                isAbsent = mrk?.isAbsent ?: false,
                grade = mrk?.grade,
                remarks = mrk?.remarks.orEmpty(),
            )
        }
    }
}
