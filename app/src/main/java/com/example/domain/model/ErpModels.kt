package com.example.domain.model

enum class UserRole(val dbValue: String, val displayLabel: String, val portalTitle: String) {
    MANAGEMENT("management", "Management / Principal", "Principal & Admin Portal"),
    TEACHER("teacher", "Teacher", "Faculty Portal"),
    PARENT("parent", "Parent / Guardian", "Parent Portal");

    companion object {
        fun fromDb(value: String?): UserRole? =
            entries.firstOrNull { it.dbValue.equals(value?.trim(), ignoreCase = true) }
    }
}

data class UserSession(
    val userId: String,
    val email: String,
    val fullName: String,
    val role: UserRole,
    val accessToken: String,
    val isSandbox: Boolean,
    val mobileNumber: String = "",
    val sessionIssuedAtMs: Long = 0L,
    val sessionExpiresAtMs: Long = 0L,
)

data class AnnouncementSummary(
    val id: String,
    val title: String,
    val body: String,
    val targetRole: String,
    val publishedLabel: String,
)

data class ActivityLogSummary(
    val id: String,
    val action: String,
    val entityType: String,
    val timestampLabel: String,
)

data class ManagementDashboardData(
    val schoolName: String,
    val principalName: String = "Dr. Ananya Rao",
    val academicYearLabel: String,
    val totalStudents: Int,
    val transferredStudentsCount: Int = 0,
    val totalTeachers: Int,
    val totalClasses: Int,
    val todayAttendancePercent: String,
    val feesCollectedInr: String,
    val pendingFeesInr: String,
    val recentAdmissionsCount: Int,
    val recentActivities: List<ActivityLogSummary>,
    val announcements: List<AnnouncementSummary>,
)

data class AssignedClassSummary(
    val id: String,
    val className: String,
    val sectionName: String,
    val subjectName: String,
    val studentCount: Int,
    val isClassTeacher: Boolean,
)

data class TeacherDashboardData(
    val teacherCode: String,
    val qualification: String,
    val assignedClasses: List<AssignedClassSummary>,
    val assignedStudentsCount: Int,
    val pendingHomeworkToReview: Int,
    val upcomingPeriodsToday: Int,
    val announcements: List<AnnouncementSummary>,
)

data class LinkedChildSummary(
    val id: String,
    val admissionNumber: String,
    val fullName: String,
    val className: String,
    val sectionName: String,
    val attendancePercent: String,
    val pendingFeeInr: String,
)

data class ParentDashboardData(
    val linkedChildren: List<LinkedChildSummary>,
    val transferredChildrenCount: Int = 0,
    val unreadNotificationsCount: Int,
    val announcements: List<AnnouncementSummary>,
)

sealed interface DashboardUiState {
    data object Loading : DashboardUiState
    data class ManagementReady(val data: ManagementDashboardData) : DashboardUiState
    data class TeacherReady(val data: TeacherDashboardData) : DashboardUiState
    data class ParentReady(val data: ParentDashboardData) : DashboardUiState
    data class Error(val message: String) : DashboardUiState
}
