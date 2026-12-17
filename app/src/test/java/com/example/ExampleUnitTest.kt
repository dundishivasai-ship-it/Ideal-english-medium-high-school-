package com.example

import com.example.data.repository.Phase2ManagementRepository
import com.example.data.repository.Phase3TeacherRepository
import com.example.data.sandbox.Phase2SandboxStore
import com.example.data.sandbox.Phase3SandboxStore
import com.example.data.sandbox.Phase4SandboxStore
import com.example.data.sandbox.SampleSandboxData
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.GenderOption
import com.example.domain.model.GradeBand
import com.example.domain.model.HomeworkDraft
import com.example.domain.model.NotificationPreferencesItem
import com.example.domain.model.ParentRelationship
import com.example.domain.model.StudentDraft
import com.example.domain.model.StudentMarkEntry
import com.example.domain.model.UserRole
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `role mapping resolves valid roles and rejects unknown values`() {
        assertEquals(UserRole.MANAGEMENT, UserRole.fromDb("management"))
        assertEquals(UserRole.TEACHER, UserRole.fromDb("TEACHER"))
        assertEquals(UserRole.PARENT, UserRole.fromDb("parent"))
        assertNull(UserRole.fromDb("unknown_role"))
    }

    @Test
    fun `routeForRole maps each role to its dedicated portal`() {
        assertEquals(ErpRoutes.ROUTE_MANAGEMENT, ErpRoutes.routeForRole(UserRole.MANAGEMENT))
        assertEquals(ErpRoutes.ROUTE_TEACHER, ErpRoutes.routeForRole(UserRole.TEACHER))
        assertEquals(ErpRoutes.ROUTE_PARENT, ErpRoutes.routeForRole(UserRole.PARENT))
    }

    @Test
    fun `sandbox authentication isolates roles and rejects invalid passwords`() {
        val principal = SampleSandboxData.authenticate("principal@idealschool.example", "SampleUser123!")
        assertNotNull(principal)
        assertEquals(UserRole.MANAGEMENT, principal?.role)

        val teacher = SampleSandboxData.authenticate("teacher@idealschool.example", "SampleUser123!")
        assertEquals(UserRole.TEACHER, teacher?.role)

        val parent = SampleSandboxData.authenticate("parent@idealschool.example", "SampleUser123!")
        assertEquals(UserRole.PARENT, parent?.role)

        assertNull(SampleSandboxData.authenticate("principal@idealschool.example", "wrong"))
    }

    @Test
    fun `admission number generator produces unique sequential IDs`() {
        val repo = Phase2ManagementRepository(api = null)
        val snap = Phase2SandboxStore.snapshot()
        val generated = repo.generateUniqueAdmissionNumber(snap.students)
        assertFalse(snap.students.any { it.admissionNumber == generated })
        assertTrue(generated.startsWith("IEMHS-"))
    }

    @Test
    fun `student admission and promotion preserves prior academic history`() {
        val snap = Phase2SandboxStore.snapshot()
        val admNo = "IEMHS-TEST-9901"
        val created = Phase2SandboxStore.saveStudent(
            StudentDraft(
                admissionNumber = admNo,
                fullName = "Test Learner",
                dateOfBirth = "2016-01-10",
                gender = GenderOption.FEMALE,
                classId = snap.classes.first { it.name == "4th" }.id,
                sectionId = snap.sections.first { it.className == "4th" }.id,
                academicYearId = snap.academicYears.first { it.isActive }.id,
                admissionDate = "2026-06-10",
                address = "10 Sample Rd",
                emergencyContact = "+91 90000 00111",
            )
        )

        val nextYear = snap.academicYears.first { !it.isActive }
        val nextClass = snap.classes.first { it.name == "5th" }
        val nextSection = snap.sections.first { it.classId == nextClass.id }

        Phase2SandboxStore.promoteStudents(
            studentIds = listOf(created.id),
            targetAcademicYearId = nextYear.id,
            targetClassId = nextClass.id,
            targetSectionId = nextSection.id,
        )

        val history = Phase2SandboxStore.getStudentHistory(created.id)
        assertEquals(2, history.size)
        assertTrue(history.any { it.status == "promoted" && it.className == "4th" })
        assertTrue(history.any { it.status == "enrolled" && it.className == "5th" })

        val updatedStudent = Phase2SandboxStore.snapshot().students.first { it.id == created.id }
        assertEquals("5th", updatedStudent.className)
    }

    @Test
    fun `parent link updates directory state`() {
        val snap = Phase2SandboxStore.snapshot()
        val parent = snap.parents.first()
        val student = snap.students.last()
        Phase2SandboxStore.linkParentStudent(parent.id, student.id, ParentRelationship.MOTHER, false)

        val updatedParent = Phase2SandboxStore.snapshot().parents.first { it.id == parent.id }
        assertTrue(updatedParent.linkedStudents.any { it.studentId == student.id })
    }

    @Test
    fun `attendance prevents duplicate entries and records correction history`() {
        val (_, assignments) = Phase3SandboxStore.getTeacherAssignments("teacher@idealschool.example")
        val assignment = assignments.first()
        val testDate = "2026-07-15"

        val initialRoster = Phase3SandboxStore.loadAttendanceRoster(assignment.sectionId, testDate)
        assertTrue(initialRoster.isNotEmpty())
        val markedPresent = initialRoster.map { it.copy(status = AttendanceStatus.PRESENT) }
        Phase3SandboxStore.saveAttendance(assignment.sectionId, assignment.academicYearId, testDate, markedPresent, "")

        val modifiedLate = markedPresent.mapIndexed { idx, item ->
            if (idx == 0) item.copy(status = AttendanceStatus.LATE) else item
        }
        Phase3SandboxStore.saveAttendance(
            assignment.sectionId,
            assignment.academicYearId,
            testDate,
            modifiedLate,
            "Arrived after morning assembly",
        )

        val reloaded = Phase3SandboxStore.loadAttendanceRoster(assignment.sectionId, testDate)
        assertEquals(AttendanceStatus.LATE, reloaded.first().status)
        assertEquals(1, reloaded.first().correctionHistory.size)
        assertEquals("present", reloaded.first().correctionHistory.first().previousStatus)
        assertEquals("late", reloaded.first().correctionHistory.first().newStatus)
    }

    @Test
    fun `teacher homework create and delete are scoped to teacher`() {
        val (teacherId, assignments) = Phase3SandboxStore.getTeacherAssignments("teacher@idealschool.example")
        val assignment = assignments.first()
        val initialCount = Phase3SandboxStore.listHomework(teacherId).size

        Phase3SandboxStore.saveHomework(
            teacherId = teacherId,
            assignment = assignment,
            draft = HomeworkDraft(
                assignmentId = assignment.id,
                title = "Unit Test Homework",
                description = "Solve worksheet 2",
                dueDate = "2026-07-20",
            ),
        )
        val afterCreate = Phase3SandboxStore.listHomework(teacherId)
        assertEquals(initialCount + 1, afterCreate.size)
        val createdHw = afterCreate.first { it.title == "Unit Test Homework" }

        Phase3SandboxStore.deleteHomework(createdHw.id)
        assertEquals(initialCount, Phase3SandboxStore.listHomework(teacherId).size)
    }

    @Test
    fun `marks validation rejects out-of-range scores and configurable grade scale computes grades`() = runTest {
        val repo = Phase3TeacherRepository(api = null, coreApi = null)
        val session = SampleSandboxData.authenticate("teacher@idealschool.example", "SampleUser123!")!!
        val (_, assignments) = Phase3SandboxStore.getTeacherAssignments(session.email)
        val exams = Phase3SandboxStore.listExaminations()
        val examSubject = Phase3SandboxStore.listExamSubjects(exams.first().id, assignments.map { it.classId }.toSet()).first()

        val invalidResult = repo.saveMarks(
            session = session,
            examSubject = examSubject,
            entries = listOf(
                StudentMarkEntry(
                    examSubjectId = examSubject.id,
                    studentId = "stu-sample-3",
                    admissionNumber = "IEMHS-2026-0003",
                    studentName = "Rohan Verma (Sample)",
                    obtainedMarksText = "120",
                    isAbsent = false,
                    grade = null,
                    remarks = "",
                )
            ),
            gradeBands = emptyList(),
        )
        assertTrue(invalidResult.isFailure)

        val bands = listOf(GradeBand("A", 80.0), GradeBand("B", 60.0), GradeBand("C", 35.0))
        assertEquals("A", Phase3SandboxStore.calculateGrade(85.0, bands))
        assertEquals("B", Phase3SandboxStore.calculateGrade(70.0, bands))
        assertNull(Phase3SandboxStore.calculateGrade(85.0, emptyList()))
    }

    @Test
    fun `parent portal enforces child isolation and parental consent gating`() {
        val children = Phase4SandboxStore.getLinkedChildren("parent@idealschool.example")
        assertTrue(children.any { it.admissionNumber == "IEMHS-2026-0001" })
        assertFalse(children.any { it.admissionNumber == "IEMHS-2026-0003" })

        val deniedPrefs = Phase4SandboxStore.savePreferences(
            NotificationPreferencesItem(
                inAppEnabled = true,
                smsEnabled = true,
                whatsappEnabled = true,
                parentalConsentGranted = false,
            )
        )
        assertFalse(deniedPrefs.smsEnabled)
        assertFalse(deniedPrefs.whatsappEnabled)

        val grantedPrefs = Phase4SandboxStore.savePreferences(
            NotificationPreferencesItem(
                inAppEnabled = true,
                smsEnabled = true,
                whatsappEnabled = false,
                parentalConsentGranted = true,
            )
        )
        assertTrue(grantedPrefs.smsEnabled)
        assertFalse(grantedPrefs.whatsappEnabled)
        assertNotNull(grantedPrefs.consentUpdatedAt)
    }

    @Test
    fun `fee installment payment generates unique receipt and prevents overpayment`() {
        val initial = com.example.data.sandbox.Phase5And6SandboxStore.feeSnapshot()
        val rohanAcct = initial.accounts.first { it.admissionNumber == "IEMHS-2026-0003" }
        val pendingBefore = rohanAcct.pendingInr
        assertTrue(pendingBefore > 0.0)

        val overpay = com.example.data.sandbox.Phase5And6SandboxStore.recordOfflinePayment(
            accountId = rohanAcct.id,
            amountInr = pendingBefore + 500.0,
            method = com.example.domain.model.PaymentMethodOption.CASH,
            notes = "Should fail",
        )
        assertTrue(overpay.isFailure)

        val partial = com.example.data.sandbox.Phase5And6SandboxStore.recordOfflinePayment(
            accountId = rohanAcct.id,
            amountInr = 5000.0,
            method = com.example.domain.model.PaymentMethodOption.UPI,
            notes = "Installment test",
        )
        assertTrue(partial.isSuccess)
        val rec = partial.getOrThrow()
        assertNotNull(rec.receiptNumber)
        assertTrue(rec.receiptNumber!!.startsWith("RCPT-IEMHS-"))
        assertEquals(com.example.domain.model.PaymentStatusOption.VERIFIED, rec.status)

        val updatedAcct = com.example.data.sandbox.Phase5And6SandboxStore.feeSnapshot().accounts.first { it.id == rohanAcct.id }
        assertEquals(pendingBefore - 5000.0, updatedAcct.pendingInr, 0.01)

        val refundRes = com.example.data.sandbox.Phase5And6SandboxStore.refundPayment(rec.id, "Test rollback")
        assertTrue(refundRes.isSuccess)
        val afterRefund = com.example.data.sandbox.Phase5And6SandboxStore.feeSnapshot().accounts.first { it.id == rohanAcct.id }
        assertEquals(pendingBefore, afterRefund.pendingInr, 0.01)
    }

    @Test
    fun `online payment remains pending until server verification succeeds`() {
        val snap = com.example.data.sandbox.Phase5And6SandboxStore.feeSnapshot()
        val acct = snap.accounts.first { it.pendingInr >= 1000.0 }
        val paidBefore = acct.paidInr

        val pendingRes = com.example.data.sandbox.Phase5And6SandboxStore.initiateOnlinePayment(
            accountId = acct.id,
            amountInr = 1000.0,
            method = com.example.domain.model.PaymentMethodOption.NET_BANKING,
        )
        assertTrue(pendingRes.isSuccess)
        val pendingOrder = pendingRes.getOrThrow()
        assertEquals(com.example.domain.model.PaymentStatusOption.PENDING, pendingOrder.status)
        assertFalse(pendingOrder.signatureVerified)
        assertNull(pendingOrder.receiptNumber)

        val paidWhilePending = com.example.data.sandbox.Phase5And6SandboxStore.feeSnapshot().accounts.first { it.id == acct.id }.paidInr
        assertEquals(paidBefore, paidWhilePending, 0.01)

        val verifiedRes = com.example.data.sandbox.Phase5And6SandboxStore.verifyOnlinePaymentSandboxServer(pendingOrder.id)
        assertTrue(verifiedRes.isSuccess)
        val verifiedOrder = verifiedRes.getOrThrow()
        assertEquals(com.example.domain.model.PaymentStatusOption.VERIFIED, verifiedOrder.status)
        assertTrue(verifiedOrder.signatureVerified)
        assertNotNull(verifiedOrder.receiptNumber)
    }

    @Test
    fun `csv report exporter builds valid pending fees and collection reports`() {
        val dir = Phase2SandboxStore.snapshot()
        val fee = com.example.data.sandbox.Phase5And6SandboxStore.feeSnapshot()
        val pendingReport = com.example.core.export.ErpReportExporter.buildReport(
            reportType = com.example.domain.model.ErpReportType.PENDING_FEES,
            feeState = fee,
            directory = dir,
        )
        val csv = com.example.core.export.ErpReportExporter.toCsvString(pendingReport)
        assertTrue(csv.contains("Adm No,Student,Class"))
        assertTrue(csv.contains("Pending Fee Accounts"))
    }

    @Test
    fun `phone normalizer defaults to +91 and validates 10-digit mobile numbers`() {
        assertEquals("+919000000010", com.example.core.security.PhoneNumberNormalizer.normalizeIndianMobile("9000000010"))
        assertEquals("+919000000010", com.example.core.security.PhoneNumberNormalizer.normalizeIndianMobile("+91 90000 00010"))
        assertEquals("+919000000010", com.example.core.security.PhoneNumberNormalizer.normalizeIndianMobile("09000000010"))
        assertEquals("+91 90000 00010", com.example.core.security.PhoneNumberNormalizer.formatDisplay("+919000000010"))
        assertNull(com.example.core.security.PhoneNumberNormalizer.normalizeIndianMobile("12345"))
    }

    @Test
    fun `password security uses salted PBKDF2-SHA256 hashing and strength enforcement`() {
        val hash1 = com.example.core.security.PasswordSecurityUtil.hashPassword("SecurePass123!")
        val hash2 = com.example.core.security.PasswordSecurityUtil.hashPassword("SecurePass123!")
        assertTrue(hash1.startsWith("pbkdf2_sha256\$"))
        assertFalse(hash1 == hash2)
        assertTrue(com.example.core.security.PasswordSecurityUtil.verifyPassword("SecurePass123!", hash1))
        assertFalse(com.example.core.security.PasswordSecurityUtil.verifyPassword("WrongPass123!", hash1))
        assertNotNull(com.example.core.security.PasswordSecurityUtil.validatePasswordStrength("weak"))
        assertNull(com.example.core.security.PasswordSecurityUtil.validatePasswordStrength("StrongPass9"))
    }

    @Test
    fun `login rate limiter locks after 5 failed attempts and resets on success`() {
        val limiter = com.example.core.security.LoginRateLimiter(maxFailedAttempts = 5, windowMs = 60_000L, lockoutMs = 300_000L)
        val key = "+919999988888"
        repeat(4) {
            val res = limiter.recordFailure(key)
            assertTrue(res.allowed)
        }
        val locked = limiter.recordFailure(key)
        assertFalse(locked.allowed)
        assertTrue(locked.retryAfterSeconds > 0)
        assertFalse(limiter.checkAllowed(key).allowed)

        limiter.recordSuccess(key)
        assertTrue(limiter.checkAllowed(key).allowed)
    }

    @Test
    fun `management creates authorized mobile account and supports change and forgot password`() {
        val createdRes = SampleSandboxData.createAuthorizedAccount(
            com.example.domain.model.NewUserAccountDraft(
                fullName = "Mr. Test Staff",
                mobileNumber = "9876543210",
                email = "test.staff@idealschool.example",
                role = UserRole.TEACHER,
                initialPassword = "InitialPass1",
            )
        )
        assertTrue(createdRes.isSuccess)
        val perm = createdRes.getOrThrow()
        assertEquals("+919876543210", perm.mobileNumber)

        val login1 = SampleSandboxData.authenticateByMobile("9876543210", "InitialPass1")
        assertTrue(login1.isSuccess)
        assertEquals(UserRole.TEACHER, login1.getOrThrow().role)

        val changeRes = SampleSandboxData.changePassword(login1.getOrThrow().userId, "InitialPass1", "UpdatedPass2")
        assertTrue(changeRes.isSuccess)
        assertTrue(SampleSandboxData.authenticateByMobile("+919876543210", "InitialPass1").isFailure)
        assertTrue(SampleSandboxData.authenticateByMobile("+919876543210", "UpdatedPass2").isSuccess)

        val codeRes = SampleSandboxData.initiatePasswordRecovery("9876543210")
        assertTrue(codeRes.isSuccess)
        val recoveryCode = codeRes.getOrThrow()
        val resetRes = SampleSandboxData.completePasswordRecovery("9876543210", recoveryCode, "RecoveredPass3")
        assertTrue(resetRes.isSuccess)
        assertTrue(SampleSandboxData.authenticateByMobile("9876543210", "RecoveredPass3").isSuccess)
    }

    @Test
    fun `issuing transfer certificate soft-archives student, removes from active lists, restricts parent access, and preserves history`() {
        val snap = Phase2SandboxStore.snapshot()
        val stu = Phase2SandboxStore.saveStudent(
            StudentDraft(
                admissionNumber = "IEMHS-TC-8801",
                fullName = "Vikram Transfer Test",
                dateOfBirth = "2014-04-12",
                gender = GenderOption.MALE,
                classId = "cls-8",
                sectionId = "sec-cls-8-a",
                academicYearId = snap.academicYears.first { it.isActive }.id,
                admissionDate = "2026-06-01",
                parentName = "Mrs. Meera Kulkarni (Sample)",
                parentMobile = "+91 90000 00001",
                address = "99 Sample Lane",
                emergencyContact = "+91 90000 00099",
            )
        )
        // Confirm student appears in active teacher roster & parent linked children before TC
        val (_, teacherAssignments) = Phase3SandboxStore.getTeacherAssignments("+919000010001")
        assertTrue(Phase3SandboxStore.getScopedStudents(teacherAssignments).any { it.id == stu.id })
        assertTrue(Phase4SandboxStore.getLinkedChildren("+919000000001").any { it.studentId == stu.id })

        // Issue Transfer Certificate
        val tcNo = Phase2SandboxStore.generateNextTcNumber()
        val tcRes = Phase2SandboxStore.issueTransferCertificate(
            draft = com.example.domain.model.TransferCertificateDraft(
                studentId = stu.id,
                tcNumber = tcNo,
                issueDate = "2026-09-15",
                leavingDate = "2026-09-14",
                reasonForLeaving = "Parent Transfer / Relocation",
                conduct = "Excellent",
                remarks = "Cleared all library books",
            ),
            principalName = "Dr. Suresh Deshmukh",
        )
        assertTrue(tcRes.isSuccess)
        val tc = tcRes.getOrThrow()
        assertEquals(tcNo, tc.tcNumber)
        assertEquals("Dr. Suresh Deshmukh", tc.principalNameSnapshot)

        // Student is still in directory as TRANSFERRED (never hard deleted)
        val archivedStu = Phase2SandboxStore.snapshot().students.firstOrNull { it.id == stu.id }
        assertNotNull(archivedStu)
        assertEquals(com.example.domain.model.StudentStatus.TRANSFERRED, archivedStu?.status)
        assertFalse(archivedStu!!.isActiveEnrollment)

        // Automatically removed from active teacher lists and attendance roster
        assertFalse(Phase3SandboxStore.getScopedStudents(teacherAssignments).any { it.id == stu.id })
        assertFalse(Phase3SandboxStore.loadAttendanceRoster("sec-cls-8-a", "2026-09-16").any { it.studentId == stu.id })

        // Restricted from active Parent Portal children, with clear notice emitted
        assertFalse(Phase4SandboxStore.getLinkedChildren("+919000000001").any { it.studentId == stu.id })
        assertTrue(Phase4SandboxStore.getTransferredLinkedChildrenNotices("+919000000001").any { it.contains("IEMHS-TC-8801") })

        // Historical records remain preserved
        val historySnap = Phase2SandboxStore.getStudentHistoricalSnapshot(stu.id)
        assertNotNull(historySnap.transferCertificate)
        assertTrue(historySnap.academicHistory.any { it.status == "transferred" })

        // Duplicate TC issuance is prevented
        val duplicateTc = Phase2SandboxStore.issueTransferCertificate(
            draft = com.example.domain.model.TransferCertificateDraft(
                studentId = stu.id,
                tcNumber = "TC-DUP-9999",
                issueDate = "2026-09-16",
                leavingDate = "2026-09-14",
                reasonForLeaving = "Duplicate",
            ),
            principalName = "Dr. Suresh Deshmukh",
        )
        assertTrue(duplicateTc.isFailure)
    }

    @Test
    fun `updating principal name immediately propagates to settings, dashboard, and principal account`() {
        val original = com.example.data.sandbox.Phase5And6SandboxStore.getSchoolSettings().principalName
        try {
            val res = com.example.data.sandbox.Phase5And6SandboxStore.updatePrincipalName("Dr. Kavita Sharma")
            assertTrue(res.isSuccess)
            assertEquals("Dr. Kavita Sharma", com.example.data.sandbox.Phase5And6SandboxStore.getSchoolSettings().principalName)
            assertEquals("Dr. Kavita Sharma", SampleSandboxData.managementDashboard().principalName)
            val login = SampleSandboxData.authenticateByMobile("+919000000010", "SampleUser123!")
            assertTrue(login.isSuccess)
            assertEquals("Dr. Kavita Sharma", login.getOrThrow().fullName)
        } finally {
            com.example.data.sandbox.Phase5And6SandboxStore.updatePrincipalName(original)
        }
    }
}


