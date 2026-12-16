package com.example.domain.model

enum class AttendanceStatus(val dbValue: String, val label: String) {
    PRESENT("present", "Present"),
    ABSENT("absent", "Absent"),
    LATE("late", "Late"),
    LEAVE("leave", "Leave");

    companion object {
        fun fromDb(value: String?): AttendanceStatus =
            entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: PRESENT
    }
}

data class AttendanceCorrectionEntry(
    val previousStatus: String,
    val newStatus: String,
    val reason: String,
    val updatedAt: String,
)

data class AttendanceRosterItem(
    val studentId: String,
    val admissionNumber: String,
    val studentName: String,
    val existingRecordId: String? = null,
    val status: AttendanceStatus = AttendanceStatus.PRESENT,
    val savedStatus: AttendanceStatus? = null,
    val remarks: String = "",
    val correctionHistory: List<AttendanceCorrectionEntry> = emptyList(),
)

data class StudentAttendanceHistoryItem(
    val id: String,
    val date: String,
    val status: AttendanceStatus,
    val remarks: String,
    val correctionsCount: Int,
)

data class StudentAttendanceStats(
    val studentId: String,
    val studentName: String,
    val admissionNumber: String,
    val totalDays: Int,
    val presentOrLateDays: Int,
    val percentage: Double,
)

data class HomeworkItem(
    val id: String,
    val teacherId: String,
    val academicYearId: String,
    val classId: String,
    val className: String,
    val sectionId: String,
    val sectionName: String,
    val subjectId: String,
    val subjectName: String,
    val title: String,
    val description: String,
    val dueDate: String,
    val attachmentUrl: String?,
    val createdDateLabel: String,
)

data class HomeworkDraft(
    val id: String? = null,
    val assignmentId: String = "",
    val title: String = "",
    val description: String = "",
    val dueDate: String = "",
    val attachmentUrl: String? = null,
)

data class TeacherScopedAssignment(
    val id: String,
    val teacherId: String,
    val academicYearId: String,
    val classId: String,
    val className: String,
    val sectionId: String,
    val sectionName: String,
    val subjectId: String,
    val subjectName: String,
    val isClassTeacher: Boolean,
)

data class TeacherScopedStudent(
    val id: String,
    val admissionNumber: String,
    val fullName: String,
    val classId: String,
    val sectionId: String,
)

data class GradeBand(
    val label: String,
    val minPercentage: Double,
)

data class ExaminationItem(
    val id: String,
    val academicYearId: String,
    val name: String,
    val startDate: String,
    val endDate: String,
    val isResultApproved: Boolean,
)

data class ExamSubjectItem(
    val id: String,
    val examinationId: String,
    val classId: String,
    val className: String,
    val subjectId: String,
    val subjectName: String,
    val examDate: String,
    val maxMarks: Double,
    val passingMarks: Double,
)

data class StudentMarkEntry(
    val id: String? = null,
    val examSubjectId: String,
    val studentId: String,
    val admissionNumber: String,
    val studentName: String,
    val obtainedMarksText: String,
    val isAbsent: Boolean,
    val grade: String?,
    val remarks: String,
)

data class ClassPerformanceSummary(
    val totalStudents: Int,
    val enteredCount: Int,
    val absentCount: Int,
    val averagePercentage: Double,
    val highestMarks: Double,
    val passedCount: Int,
)

data class TeacherPortalState(
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val teacherId: String = "",
    val assignments: List<TeacherScopedAssignment> = emptyList(),
    val sectionStudents: List<TeacherScopedStudent> = emptyList(),
    val attendanceDate: String = "",
    val attendanceRoster: List<AttendanceRosterItem> = emptyList(),
    val studentAttendanceStats: List<StudentAttendanceStats> = emptyList(),
    val selectedStudentHistory: List<StudentAttendanceHistoryItem> = emptyList(),
    val homeworkList: List<HomeworkItem> = emptyList(),
    val examinations: List<ExaminationItem> = emptyList(),
    val examSubjects: List<ExamSubjectItem> = emptyList(),
    val markEntries: List<StudentMarkEntry> = emptyList(),
    val gradeBands: List<GradeBand> = emptyList(),
    val feedbackMessage: String? = null,
    val errorMessage: String? = null,
)
