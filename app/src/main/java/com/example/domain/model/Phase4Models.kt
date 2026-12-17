package com.example.domain.model

data class ParentChildProfile(
    val studentId: String,
    val admissionNumber: String,
    val fullName: String,
    val dateOfBirth: String,
    val gender: GenderOption,
    val classId: String,
    val className: String,
    val sectionId: String,
    val sectionName: String,
    val academicYearName: String,
    val address: String,
    val emergencyContact: String,
)

data class ParentChildAttendanceDay(
    val id: String,
    val date: String,
    val status: AttendanceStatus,
    val remarks: String,
)

data class ParentChildAttendanceSummary(
    val totalDays: Int,
    val presentDays: Int,
    val absentDays: Int,
    val lateDays: Int,
    val leaveDays: Int,
    val percentage: Double,
    val recentDays: List<ParentChildAttendanceDay>,
)

data class ParentSubjectMark(
    val subjectName: String,
    val maxMarks: Double,
    val passingMarks: Double,
    val obtainedMarks: Double?,
    val isAbsent: Boolean,
    val grade: String?,
    val remarks: String,
)

data class ParentExamResult(
    val examinationId: String,
    val examinationName: String,
    val examDatesLabel: String,
    val isResultApproved: Boolean,
    val subjectMarks: List<ParentSubjectMark>,
    val totalObtained: Double,
    val totalMax: Double,
    val overallPercentage: Double,
)

data class TimetableSlotItem(
    val id: String,
    val dayOfWeek: Int, // 1 = Monday .. 6 = Saturday
    val periodNumber: Int,
    val startTime: String,
    val endTime: String,
    val className: String,
    val sectionName: String,
    val subjectName: String,
    val teacherName: String,
) {
    val dayName: String
        get() = when (dayOfWeek) {
            1 -> "Monday"
            2 -> "Tuesday"
            3 -> "Wednesday"
            4 -> "Thursday"
            5 -> "Friday"
            6 -> "Saturday"
            else -> "Day $dayOfWeek"
        }
}

data class NotificationItem(
    val id: String,
    val eventType: String,
    val title: String,
    val message: String,
    val isRead: Boolean,
    val createdLabel: String,
)

data class NotificationPreferencesItem(
    val inAppEnabled: Boolean = true,
    val smsEnabled: Boolean = false,
    val whatsappEnabled: Boolean = false,
    val parentalConsentGranted: Boolean = false,
    val consentUpdatedAt: String? = null,
)

data class ParentPortalState(
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val children: List<ParentChildProfile> = emptyList(),
    val transferredStudentNotices: List<String> = emptyList(),
    val selectedChildId: String = "",
    val attendanceSummary: ParentChildAttendanceSummary = ParentChildAttendanceSummary(0, 0, 0, 0, 0, 0.0, emptyList()),
    val homeworkList: List<HomeworkItem> = emptyList(),
    val examResults: List<ParentExamResult> = emptyList(),
    val timetableSlots: List<TimetableSlotItem> = emptyList(),
    val notifications: List<NotificationItem> = emptyList(),
    val preferences: NotificationPreferencesItem = NotificationPreferencesItem(),
    val announcements: List<AnnouncementSummary> = emptyList(),
    val feedbackMessage: String? = null,
    val errorMessage: String? = null,
) {
    val selectedChild: ParentChildProfile?
        get() = children.firstOrNull { it.studentId == selectedChildId } ?: children.firstOrNull()
}
