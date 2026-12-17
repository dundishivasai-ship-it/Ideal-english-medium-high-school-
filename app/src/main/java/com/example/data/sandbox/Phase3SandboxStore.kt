package com.example.data.sandbox

import com.example.domain.model.AttendanceCorrectionEntry
import com.example.domain.model.AttendanceRosterItem
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.ExamSubjectItem
import com.example.domain.model.ExaminationItem
import com.example.domain.model.GradeBand
import com.example.domain.model.HomeworkDraft
import com.example.domain.model.HomeworkItem
import com.example.domain.model.StudentAttendanceHistoryItem
import com.example.domain.model.StudentAttendanceStats
import com.example.domain.model.StudentMarkEntry
import com.example.domain.model.TeacherScopedAssignment
import com.example.domain.model.TeacherScopedStudent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Stateful synthetic sandbox store for Phase 3 Teacher Portal testing.
 * Strictly scopes access to the logged-in teacher's assigned sections & subjects.
 */
object Phase3SandboxStore {

    private data class SandboxAttendance(
        val id: String,
        val studentId: String,
        val sectionId: String,
        val academicYearId: String,
        val date: String,
        val status: AttendanceStatus,
        val remarks: String,
        val correctionHistory: List<AttendanceCorrectionEntry>,
    )

    private data class SandboxMark(
        val id: String,
        val examSubjectId: String,
        val studentId: String,
        val obtainedMarks: Double?,
        val isAbsent: Boolean,
        val grade: String?,
        val remarks: String,
    )

    private val attendanceRecords = mutableListOf<SandboxAttendance>()
    private val homeworkItems = mutableListOf<HomeworkItem>()
    private val examinations = mutableListOf<ExaminationItem>()
    private val examSubjects = mutableListOf<ExamSubjectItem>()
    private val marks = mutableListOf<SandboxMark>()

    // Configurable by management; empty until configured so no grading policy is invented
    private val configuredGradeBands = mutableListOf<GradeBand>()

    private var seeded = false

    private fun ensureSeeded() {
        if (seeded) return
        seeded = true

        val snap = Phase2SandboxStore.snapshot()
        val activeYear = snap.academicYears.firstOrNull { it.isActive } ?: snap.academicYears.first()
        val teacher = snap.teachers.firstOrNull { it.email.equals("teacher@idealschool.example", ignoreCase = true) }
            ?: snap.teachers.first()
        val assignment = teacher.assignments.firstOrNull() ?: return

        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val sectionStudents = snap.students.filter { !it.isArchived && it.sectionId == assignment.sectionId }

        sectionStudents.forEach { stu ->
            attendanceRecords.add(
                SandboxAttendance(
                    id = "att-${UUID.randomUUID().toString().take(8)}",
                    studentId = stu.id,
                    sectionId = stu.sectionId,
                    academicYearId = activeYear.id,
                    date = today,
                    status = AttendanceStatus.PRESENT,
                    remarks = "",
                    correctionHistory = emptyList(),
                )
            )
        }

        homeworkItems.add(
            HomeworkItem(
                id = "hw-sample-1",
                teacherId = teacher.id,
                academicYearId = activeYear.id,
                classId = assignment.classId,
                className = assignment.className,
                sectionId = assignment.sectionId,
                sectionName = assignment.sectionName,
                subjectId = assignment.subjectId,
                subjectName = assignment.subjectName,
                title = "[Sample] Linear Equations Practice",
                description = "Complete exercises 4.1 and 4.2 in your classwork notebook.",
                dueDate = today,
                attachmentUrl = null,
                createdDateLabel = today,
            )
        )

        val examId = "exam-sample-1"
        examinations.add(
            ExaminationItem(
                id = examId,
                academicYearId = activeYear.id,
                name = "[Sample] Unit Assessment",
                startDate = activeYear.startDate,
                endDate = activeYear.endDate,
                isResultApproved = false,
            )
        )

        examSubjects.add(
            ExamSubjectItem(
                id = "es-sample-1",
                examinationId = examId,
                classId = assignment.classId,
                className = assignment.className,
                subjectId = assignment.subjectId,
                subjectName = assignment.subjectName,
                examDate = today,
                maxMarks = 100.0,
                passingMarks = 35.0,
            )
        )
    }

    fun getTeacherAssignments(teacherIdentifier: String): Pair<String, List<TeacherScopedAssignment>> {
        ensureSeeded()
        val snap = Phase2SandboxStore.snapshot()
        val normPhone = com.example.core.security.PhoneNumberNormalizer.normalizeIndianMobile(teacherIdentifier)
        val teacher = snap.teachers.firstOrNull { t ->
            t.email.equals(teacherIdentifier, ignoreCase = true) ||
                (normPhone != null && com.example.core.security.PhoneNumberNormalizer.normalizeIndianMobile(t.contactNumber) == normPhone)
        } ?: snap.teachers.first()
        val scoped = teacher.assignments.map {
            TeacherScopedAssignment(
                id = it.id,
                teacherId = it.teacherId,
                academicYearId = it.academicYearId,
                classId = it.classId,
                className = it.className,
                sectionId = it.sectionId,
                sectionName = it.sectionName,
                subjectId = it.subjectId,
                subjectName = it.subjectName,
                isClassTeacher = it.isClassTeacher,
            )
        }
        return teacher.id to scoped
    }

    fun getScopedStudents(assignments: List<TeacherScopedAssignment>): List<TeacherScopedStudent> {
        ensureSeeded()
        val allowedSectionIds = assignments.map { it.sectionId }.toSet()
        return Phase2SandboxStore.snapshot().students
            .filter { it.isActiveEnrollment && it.sectionId in allowedSectionIds }
            .map {
                TeacherScopedStudent(
                    id = it.id,
                    admissionNumber = it.admissionNumber,
                    fullName = it.fullName,
                    classId = it.classId,
                    sectionId = it.sectionId,
                )
            }
    }

    fun loadAttendanceRoster(sectionId: String, date: String): List<AttendanceRosterItem> {
        ensureSeeded()
        val students = Phase2SandboxStore.snapshot().students
            .filter { it.isActiveEnrollment && it.sectionId == sectionId }
            .sortedBy { it.fullName }

        return students.map { stu ->
            val existing = attendanceRecords.firstOrNull { it.studentId == stu.id && it.date == date }
            AttendanceRosterItem(
                studentId = stu.id,
                admissionNumber = stu.admissionNumber,
                studentName = stu.fullName,
                existingRecordId = existing?.id,
                status = existing?.status ?: AttendanceStatus.PRESENT,
                savedStatus = existing?.status,
                remarks = existing?.remarks.orEmpty(),
                correctionHistory = existing?.correctionHistory.orEmpty(),
            )
        }
    }

    fun saveAttendance(
        sectionId: String,
        academicYearId: String,
        date: String,
        entries: List<AttendanceRosterItem>,
        correctionReason: String,
    ) {
        ensureSeeded()
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())

        entries.forEach { entry ->
            val idx = attendanceRecords.indexOfFirst { it.studentId == entry.studentId && it.date == date }
            if (idx >= 0) {
                val prev = attendanceRecords[idx]
                val updatedHistory = if (prev.status != entry.status) {
                    prev.correctionHistory + AttendanceCorrectionEntry(
                        previousStatus = prev.status.dbValue,
                        newStatus = entry.status.dbValue,
                        reason = correctionReason.ifBlank { "Updated by teacher" },
                        updatedAt = timestamp,
                    )
                } else {
                    prev.correctionHistory
                }
                attendanceRecords[idx] = prev.copy(
                    status = entry.status,
                    remarks = entry.remarks,
                    correctionHistory = updatedHistory,
                )
            } else {
                attendanceRecords.add(
                    SandboxAttendance(
                        id = "att-${UUID.randomUUID().toString().take(8)}",
                        studentId = entry.studentId,
                        sectionId = sectionId,
                        academicYearId = academicYearId,
                        date = date,
                        status = entry.status,
                        remarks = entry.remarks,
                        correctionHistory = emptyList(),
                    )
                )
            }
        }
    }

    fun getSectionAttendanceStats(sectionId: String): List<StudentAttendanceStats> {
        ensureSeeded()
        val students = Phase2SandboxStore.snapshot().students
            .filter { it.isActiveEnrollment && it.sectionId == sectionId }
        return students.map { stu ->
            val recs = attendanceRecords.filter { it.studentId == stu.id }
            val present = recs.count { it.status == AttendanceStatus.PRESENT || it.status == AttendanceStatus.LATE }
            val pct = if (recs.isEmpty()) 0.0 else (present * 100.0) / recs.size
            StudentAttendanceStats(
                studentId = stu.id,
                studentName = stu.fullName,
                admissionNumber = stu.admissionNumber,
                totalDays = recs.size,
                presentOrLateDays = present,
                percentage = pct,
            )
        }
    }

    fun getStudentAttendanceHistory(studentId: String): List<StudentAttendanceHistoryItem> {
        ensureSeeded()
        return attendanceRecords
            .filter { it.studentId == studentId }
            .sortedByDescending { it.date }
            .map {
                StudentAttendanceHistoryItem(
                    id = it.id,
                    date = it.date,
                    status = it.status,
                    remarks = it.remarks,
                    correctionsCount = it.correctionHistory.size,
                )
            }
    }

    fun listHomework(teacherId: String): List<HomeworkItem> {
        ensureSeeded()
        return homeworkItems.filter { it.teacherId == teacherId }.sortedByDescending { it.dueDate }
    }

    fun saveHomework(
        teacherId: String,
        assignment: TeacherScopedAssignment,
        draft: HomeworkDraft,
    ) {
        ensureSeeded()
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val idx = homeworkItems.indexOfFirst { it.id == draft.id }
        if (idx >= 0) {
            homeworkItems[idx] = homeworkItems[idx].copy(
                academicYearId = assignment.academicYearId,
                classId = assignment.classId,
                className = assignment.className,
                sectionId = assignment.sectionId,
                sectionName = assignment.sectionName,
                subjectId = assignment.subjectId,
                subjectName = assignment.subjectName,
                title = draft.title.trim(),
                description = draft.description.trim(),
                dueDate = draft.dueDate.trim(),
                attachmentUrl = draft.attachmentUrl,
            )
        } else {
            homeworkItems.add(
                0,
                HomeworkItem(
                    id = "hw-${UUID.randomUUID().toString().take(8)}",
                    teacherId = teacherId,
                    academicYearId = assignment.academicYearId,
                    classId = assignment.classId,
                    className = assignment.className,
                    sectionId = assignment.sectionId,
                    sectionName = assignment.sectionName,
                    subjectId = assignment.subjectId,
                    subjectName = assignment.subjectName,
                    title = draft.title.trim(),
                    description = draft.description.trim(),
                    dueDate = draft.dueDate.trim(),
                    attachmentUrl = draft.attachmentUrl,
                    createdDateLabel = today,
                ),
            )
        }
    }

    fun deleteHomework(homeworkId: String) {
        ensureSeeded()
        homeworkItems.removeAll { it.id == homeworkId }
    }

    fun listExaminations(): List<ExaminationItem> {
        ensureSeeded()
        return examinations.toList()
    }

    fun listExamSubjects(examinationId: String, allowedClassIds: Set<String>): List<ExamSubjectItem> {
        ensureSeeded()
        return examSubjects.filter { it.examinationId == examinationId && it.classId in allowedClassIds }
    }

    fun getGradeBands(): List<GradeBand> = configuredGradeBands.toList()

    fun loadMarkEntries(examSubject: ExamSubjectItem, allowedSectionIds: Set<String>): List<StudentMarkEntry> {
        ensureSeeded()
        val students = Phase2SandboxStore.snapshot().students
            .filter { it.isActiveEnrollment && it.classId == examSubject.classId && it.sectionId in allowedSectionIds }
            .sortedBy { it.fullName }

        return students.map { stu ->
            val existing = marks.firstOrNull { it.examSubjectId == examSubject.id && it.studentId == stu.id }
            StudentMarkEntry(
                id = existing?.id,
                examSubjectId = examSubject.id,
                studentId = stu.id,
                admissionNumber = stu.admissionNumber,
                studentName = stu.fullName,
                obtainedMarksText = existing?.obtainedMarks?.let {
                    if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
                }.orEmpty(),
                isAbsent = existing?.isAbsent ?: false,
                grade = existing?.grade,
                remarks = existing?.remarks.orEmpty(),
            )
        }
    }

    fun saveMarks(examSubject: ExamSubjectItem, entries: List<StudentMarkEntry>) {
        ensureSeeded()
        entries.forEach { entry ->
            val obtained = if (entry.isAbsent) null else entry.obtainedMarksText.toDoubleOrNull()
            val pct = if (obtained != null && examSubject.maxMarks > 0) (obtained * 100.0) / examSubject.maxMarks else null
            val grade = calculateGrade(pct, configuredGradeBands)

            val idx = marks.indexOfFirst { it.examSubjectId == examSubject.id && it.studentId == entry.studentId }
            if (idx >= 0) {
                marks[idx] = marks[idx].copy(
                    obtainedMarks = obtained,
                    isAbsent = entry.isAbsent,
                    grade = grade,
                    remarks = entry.remarks,
                )
            } else {
                marks.add(
                    SandboxMark(
                        id = "mrk-${UUID.randomUUID().toString().take(8)}",
                        examSubjectId = examSubject.id,
                        studentId = entry.studentId,
                        obtainedMarks = obtained,
                        isAbsent = entry.isAbsent,
                        grade = grade,
                        remarks = entry.remarks,
                    )
                )
            }
        }
    }

    fun calculateGrade(percentage: Double?, bands: List<GradeBand>): String? {
        if (percentage == null || bands.isEmpty()) return null
        return bands.sortedByDescending { it.minPercentage }
            .firstOrNull { percentage >= it.minPercentage }
            ?.label
    }
}
