package com.example.data.sandbox

import com.example.domain.model.ActivityLogSummary
import com.example.domain.model.AnnouncementSummary
import com.example.domain.model.AssignedClassSummary
import com.example.domain.model.LinkedChildSummary
import com.example.domain.model.ManagementDashboardData
import com.example.domain.model.ParentDashboardData
import com.example.domain.model.TeacherDashboardData
import com.example.domain.model.UserRole
import com.example.domain.model.UserSession

/**
 * Synthetic development-only sample sandbox used ONLY when Supabase credentials
 * are not configured in AI Studio Secrets. Contains zero real student PII.
 */
object SampleSandboxData {

    data class SandboxAccount(
        val email: String,
        val password: String,
        val fullName: String,
        val role: UserRole,
        val userId: String,
    )

    val accounts = listOf(
        SandboxAccount(
            email = "principal@idealschool.example",
            password = "SampleUser123!",
            fullName = "Dr. Ananya Rao (Sample Principal)",
            role = UserRole.MANAGEMENT,
            userId = "00000000-0000-0000-0000-000000000001",
        ),
        SandboxAccount(
            email = "teacher@idealschool.example",
            password = "SampleUser123!",
            fullName = "Mr. Karthik Nair (Sample Teacher)",
            role = UserRole.TEACHER,
            userId = "00000000-0000-0000-0000-000000000002",
        ),
        SandboxAccount(
            email = "parent@idealschool.example",
            password = "SampleUser123!",
            fullName = "Mrs. Meera Kulkarni (Sample Parent)",
            role = UserRole.PARENT,
            userId = "00000000-0000-0000-0000-000000000003",
        ),
    )

    fun authenticate(email: String, password: String): UserSession? {
        val account = accounts.firstOrNull {
            it.email.equals(email.trim(), ignoreCase = true) && it.password == password
        } ?: return null

        return UserSession(
            userId = account.userId,
            email = account.email,
            fullName = account.fullName,
            role = account.role,
            accessToken = "sandbox-local-token-${account.role.dbValue}",
            isSandbox = true,
        )
    }

    private val sampleAnnouncements = listOf(
        AnnouncementSummary(
            id = "ann-1",
            title = "[Sample] Academic Year Configuration Ready",
            body = "Management can configure academic year dates, fee structures, and grading scales once connected to Supabase.",
            targetRole = "all",
            publishedLabel = "Sample Preview",
        ),
        AnnouncementSummary(
            id = "ann-2",
            title = "[Sample] Parent-Teacher Review Schedule",
            body = "This is a synthetic sample notice demonstrating role-scoped announcements in Phase 1.",
            targetRole = "all",
            publishedLabel = "Sample Preview",
        ),
    )

    fun managementDashboard(): ManagementDashboardData {
        val snapshot = Phase2SandboxStore.snapshot()
        val activeStudents = snapshot.students.count { !it.isArchived }
        val activeTeachers = snapshot.teachers.count { it.accountStatus.dbValue == "active" }
        val activeYear = snapshot.academicYears.firstOrNull { it.isActive }?.name ?: "Configurable by Management"
        val feeSnap = Phase5And6SandboxStore.feeSnapshot()
        val collected = feeSnap.totalCollectedInr.toLong()
        val pending = feeSnap.totalPendingInr.toLong()
        val allAttHistory = snapshot.students.flatMap { Phase3SandboxStore.getStudentAttendanceHistory(it.id) }
        val attLabel = if (allAttHistory.isEmpty()) {
            "Ready (Mark Daily)"
        } else {
            val present = allAttHistory.count { it.status.dbValue == "present" || it.status.dbValue == "late" }
            String.format(java.util.Locale.US, "%.1f%%", (present * 100.0) / allAttHistory.size)
        }

        return ManagementDashboardData(
            schoolName = "Ideal English Medium High School",
            academicYearLabel = activeYear,
            totalStudents = activeStudents,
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

    fun teacherDashboard(): TeacherDashboardData {
        val (teacherId, scopedAssignments) = Phase3SandboxStore.getTeacherAssignments("teacher@idealschool.example")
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

    fun parentDashboard(): ParentDashboardData {
        val children = Phase4SandboxStore.getLinkedChildren("parent@idealschool.example")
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
                attendancePercent = String.format(java.util.Locale.US, "%.1f%%", att.percentage),
                pendingFeeInr = "₹%,d".format(pending),
            )
        }
        return ParentDashboardData(
            linkedChildren = summaries,
            unreadNotificationsCount = Phase4SandboxStore.listNotifications().count { !it.isRead },
            announcements = Phase5And6SandboxStore.listAnnouncements().filter {
                it.targetRole == "all" || it.targetRole == "parent"
            },
        )
    }
}
