package com.example.data.sandbox

import com.example.domain.model.AttendanceStatus
import com.example.domain.model.HomeworkItem
import com.example.domain.model.NotificationItem
import com.example.domain.model.NotificationPreferencesItem
import com.example.domain.model.ParentChildAttendanceDay
import com.example.domain.model.ParentChildAttendanceSummary
import com.example.domain.model.ParentChildProfile
import com.example.domain.model.ParentExamResult
import com.example.domain.model.ParentSubjectMark
import com.example.domain.model.TimetableSlotItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Stateful synthetic sandbox store for Phase 4 Parent Portal testing.
 * Strictly isolates linked children of the logged-in parent (parent@idealschool.example -> par-1).
 */
object Phase4SandboxStore {

    private val notifications = mutableListOf(
        NotificationItem(
            id = "not-1",
            eventType = "attendance",
            title = "[Sample] Morning Attendance Marked",
            message = "Aarav Kulkarni (Class 6th-A) was marked Present for today.",
            isRead = false,
            createdLabel = "Sample Preview",
        ),
        NotificationItem(
            id = "not-2",
            eventType = "exam_result",
            title = "[Sample] Term Assessment Approved",
            message = "Report card for Mid-Term Sample Assessment is now available for download.",
            isRead = false,
            createdLabel = "Sample Preview",
        ),
    )

    private var preferences = NotificationPreferencesItem(
        inAppEnabled = true,
        smsEnabled = false,
        whatsappEnabled = false,
        parentalConsentGranted = false,
        consentUpdatedAt = null,
    )

    fun getLinkedChildren(parentIdentifier: String): List<ParentChildProfile> {
        val snap = Phase2SandboxStore.snapshot()
        val parent = findParent(snap, parentIdentifier) ?: return emptyList()

        val linkedIds = parent.linkedStudents.map { it.studentId }.toSet()
        return snap.students
            .filter { it.isActiveEnrollment && it.id in linkedIds }
            .map { stu ->
                ParentChildProfile(
                    studentId = stu.id,
                    admissionNumber = stu.admissionNumber,
                    fullName = stu.fullName,
                    dateOfBirth = stu.dateOfBirth,
                    gender = stu.gender,
                    classId = stu.classId,
                    className = stu.className,
                    sectionId = stu.sectionId,
                    sectionName = stu.sectionName,
                    academicYearName = stu.academicYearName,
                    address = stu.address,
                    emergencyContact = stu.emergencyContact,
                )
            }
    }

    fun getTransferredLinkedChildrenNotices(parentIdentifier: String): List<String> {
        val snap = Phase2SandboxStore.snapshot()
        val parent = findParent(snap, parentIdentifier) ?: return emptyList()
        val linkedIds = parent.linkedStudents.map { it.studentId }.toSet()
        return snap.students
            .filter { !it.isActiveEnrollment && it.id in linkedIds }
            .map { stu ->
                val tcSuffix = stu.transferCertificate?.tcNumber?.let { " (TC: $it)" }.orEmpty()
                "${stu.fullName} [${stu.admissionNumber}]$tcSuffix — Status: ${stu.status.label}. Active portal access is restricted."
            }
    }

    private fun findParent(
        snap: com.example.domain.model.ManagementDirectoryState,
        parentIdentifier: String,
    ): com.example.domain.model.ParentRecord? {
        val normPhone = com.example.core.security.PhoneNumberNormalizer.normalizeIndianMobile(parentIdentifier)
        return snap.parents.firstOrNull { p ->
            p.email.equals(parentIdentifier, ignoreCase = true) ||
                (normPhone != null && com.example.core.security.PhoneNumberNormalizer.normalizeIndianMobile(p.mobileNumber) == normPhone)
        }
    }

    fun getAttendanceSummary(studentId: String): ParentChildAttendanceSummary {
        val history = Phase3SandboxStore.getStudentAttendanceHistory(studentId)
        val days = if (history.isNotEmpty()) {
            history.map {
                ParentChildAttendanceDay(it.id, it.date, it.status, it.remarks)
            }
        } else {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            listOf(
                ParentChildAttendanceDay("day-1", today, AttendanceStatus.PRESENT, "Sample day"),
            )
        }
        val present = days.count { it.status == AttendanceStatus.PRESENT }
        val absent = days.count { it.status == AttendanceStatus.ABSENT }
        val late = days.count { it.status == AttendanceStatus.LATE }
        val leave = days.count { it.status == AttendanceStatus.LEAVE }
        val pct = if (days.isEmpty()) 0.0 else ((present + late) * 100.0) / days.size
        return ParentChildAttendanceSummary(
            totalDays = days.size,
            presentDays = present,
            absentDays = absent,
            lateDays = late,
            leaveDays = leave,
            percentage = pct,
            recentDays = days,
        )
    }

    fun getHomeworkForChild(child: ParentChildProfile): List<HomeworkItem> {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val teacherHw = Phase2SandboxStore.snapshot().teachers.flatMap { t ->
            Phase3SandboxStore.listHomework(t.id)
        }.filter { it.sectionId == child.sectionId }

        if (teacherHw.isNotEmpty()) return teacherHw

        return listOf(
            HomeworkItem(
                id = "hw-parent-sample-${child.studentId}",
                teacherId = "tch-2",
                academicYearId = "ay-sample-2026",
                classId = child.classId,
                className = child.className,
                sectionId = child.sectionId,
                sectionName = child.sectionName,
                subjectId = "sub-eng",
                subjectName = "English",
                title = "[Sample] Reading Comprehension Unit 2",
                description = "Read Chapter 2 and answer questions 1 to 5 in your notebook.",
                dueDate = today,
                attachmentUrl = null,
                createdDateLabel = today,
            )
        )
    }

    fun getExamResultsForChild(child: ParentChildProfile): List<ParentExamResult> {
        val marks = listOf(
            ParentSubjectMark("English", 100.0, 35.0, 86.0, false, null, "Good"),
            ParentSubjectMark("Mathematics", 100.0, 35.0, 91.0, false, null, "Very Good"),
            ParentSubjectMark("Science", 100.0, 35.0, 84.0, false, null, "Consistent"),
            ParentSubjectMark("Social Studies", 100.0, 35.0, 79.0, false, null, ""),
        )
        val totalObt = marks.sumOf { it.obtainedMarks ?: 0.0 }
        val totalMax = marks.sumOf { it.maxMarks }
        val pct = if (totalMax > 0) (totalObt * 100.0) / totalMax else 0.0

        return listOf(
            ParentExamResult(
                examinationId = "exam-parent-sample-1",
                examinationName = "[Sample] Term Assessment (${child.className}-${child.sectionName})",
                examDatesLabel = "Sample Term Schedule",
                isResultApproved = true,
                subjectMarks = marks,
                totalObtained = totalObt,
                totalMax = totalMax,
                overallPercentage = pct,
            )
        )
    }

    fun getTimetableForChild(child: ParentChildProfile): List<TimetableSlotItem> {
        val managed = Phase5And6SandboxStore.listTimetable().filter {
            it.className == child.className && it.sectionName == child.sectionName
        }
        if (managed.isNotEmpty()) return managed
        return listOf(
            TimetableSlotItem("tt-1", 1, 1, "09:00", "09:45", child.className, child.sectionName, "English", "Ms. Priya Sharma (Sample)"),
            TimetableSlotItem("tt-2", 1, 2, "09:45", "10:30", child.className, child.sectionName, "Mathematics", "Mr. Karthik Nair (Sample)"),
            TimetableSlotItem("tt-3", 1, 3, "10:45", "11:30", child.className, child.sectionName, "Science", "Faculty (Sample)"),
            TimetableSlotItem("tt-4", 2, 1, "09:00", "09:45", child.className, child.sectionName, "Mathematics", "Mr. Karthik Nair (Sample)"),
            TimetableSlotItem("tt-5", 2, 2, "09:45", "10:30", child.className, child.sectionName, "Social Studies", "Faculty (Sample)"),
            TimetableSlotItem("tt-6", 3, 1, "09:00", "09:45", child.className, child.sectionName, "Computer Science", "Faculty (Sample)"),
            TimetableSlotItem("tt-7", 4, 1, "09:00", "09:45", child.className, child.sectionName, "English", "Ms. Priya Sharma (Sample)"),
            TimetableSlotItem("tt-8", 5, 1, "09:00", "09:45", child.className, child.sectionName, "Science", "Faculty (Sample)"),
            TimetableSlotItem("tt-9", 6, 1, "09:00", "09:45", child.className, child.sectionName, "Mathematics", "Mr. Karthik Nair (Sample)"),
        )
    }

    fun listNotifications(): List<NotificationItem> = notifications.toList()

    fun markNotificationRead(id: String) {
        val idx = notifications.indexOfFirst { it.id == id }
        if (idx >= 0) {
            notifications[idx] = notifications[idx].copy(isRead = true)
        }
    }

    fun getPreferences(): NotificationPreferencesItem = preferences

    fun savePreferences(updated: NotificationPreferencesItem): NotificationPreferencesItem {
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        preferences = updated.copy(
            smsEnabled = if (updated.parentalConsentGranted) updated.smsEnabled else false,
            whatsappEnabled = if (updated.parentalConsentGranted) updated.whatsappEnabled else false,
            consentUpdatedAt = timestamp,
        )
        return preferences
    }
}
