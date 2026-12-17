package com.example.data.sandbox

import com.example.domain.model.AcademicYearItem
import com.example.domain.model.GenderOption
import com.example.domain.model.ManagementDirectoryState
import com.example.domain.model.ParentChildLink
import com.example.domain.model.ParentDraft
import com.example.domain.model.ParentRecord
import com.example.domain.model.ParentRelationship
import com.example.domain.model.SchoolClassItem
import com.example.domain.model.SectionItem
import com.example.domain.model.StudentAcademicHistoryItem
import com.example.domain.model.StudentDraft
import com.example.domain.model.StudentRecord
import com.example.domain.model.SubjectItem
import com.example.domain.model.TeacherAccountStatus
import com.example.domain.model.TeacherAssignmentRecord
import com.example.domain.model.TeacherDraft
import com.example.domain.model.TeacherRecord
import java.util.UUID

/**
 * Stateful synthetic sandbox store used ONLY when Supabase credentials are not configured.
 * Contains zero real student/teacher/parent PII.
 */
object Phase2SandboxStore {

    private val academicYears = mutableListOf(
        AcademicYearItem(
            id = "ay-sample-2026",
            name = "2026-2027 (Sample)",
            startDate = "2026-06-01",
            endDate = "2027-04-30",
            isActive = true,
        ),
        AcademicYearItem(
            id = "ay-sample-2027",
            name = "2027-2028 (Next Sample)",
            startDate = "2027-06-01",
            endDate = "2028-04-30",
            isActive = false,
        ),
    )

    private val classes = mutableListOf(
        SchoolClassItem("cls-nur", "Nursery", 0),
        SchoolClassItem("cls-lkg", "LKG", 1),
        SchoolClassItem("cls-ukg", "UKG", 2),
        SchoolClassItem("cls-1", "1st", 3),
        SchoolClassItem("cls-2", "2nd", 4),
        SchoolClassItem("cls-3", "3rd", 5),
        SchoolClassItem("cls-4", "4th", 6),
        SchoolClassItem("cls-5", "5th", 7),
        SchoolClassItem("cls-6", "6th", 8),
        SchoolClassItem("cls-7", "7th", 9),
        SchoolClassItem("cls-8", "8th", 10),
        SchoolClassItem("cls-9", "9th", 11),
        SchoolClassItem("cls-10", "10th", 12),
    )

    private val sections = classes.flatMap { cls ->
        listOf(
            SectionItem("sec-${cls.id}-a", cls.id, cls.name, "A", 40),
            SectionItem("sec-${cls.id}-b", cls.id, cls.name, "B", 40),
        )
    }.toMutableList()

    private val subjects = mutableListOf(
        SubjectItem("sub-eng", "ENG", "English", "English Literature & Grammar"),
        SubjectItem("sub-math", "MATH", "Mathematics", "Core Mathematics"),
        SubjectItem("sub-sci", "SCI", "Science", "General & Physical Sciences"),
        SubjectItem("sub-soc", "SOC", "Social Studies", "History, Civics & Geography"),
        SubjectItem("sub-comp", "COMP", "Computer Science", "Digital Literacy & Computing"),
    )

    private val parents = mutableListOf(
        ParentRecord(
            id = "par-1",
            fullName = "Mrs. Meera Kulkarni (Sample)",
            mobileNumber = "+91 90000 00001",
            email = "parent@idealschool.example",
            address = "12 Sample Residency, Vidya Nagar",
            emergencyContact = "+91 90000 00099",
        ),
        ParentRecord(
            id = "par-2",
            fullName = "Mr. Rajesh Verma (Sample)",
            mobileNumber = "+91 90000 00002",
            email = "verma.sample@idealschool.example",
            address = "44 Sample Enclave, Station Road",
            emergencyContact = "+91 90000 00098",
        ),
    )

    private val students = mutableListOf(
        StudentRecord(
            id = "stu-sample-1",
            admissionNumber = "IEMHS-2026-0001",
            fullName = "Aarav Kulkarni (Sample)",
            dateOfBirth = "2015-05-14",
            gender = GenderOption.MALE,
            classId = "cls-6",
            className = "6th",
            sectionId = "sec-cls-6-a",
            sectionName = "A",
            academicYearId = "ay-sample-2026",
            academicYearName = "2026-2027 (Sample)",
            admissionDate = "2026-06-02",
            photoUrl = null,
            parentName = "Mrs. Meera Kulkarni (Sample)",
            parentMobile = "+91 90000 00001",
            address = "12 Sample Residency, Vidya Nagar",
            emergencyContact = "+91 90000 00099",
            previousSchool = "Sample Primary Academy",
            isArchived = false,
        ),
        StudentRecord(
            id = "stu-sample-2",
            admissionNumber = "IEMHS-2026-0002",
            fullName = "Diya Kulkarni (Sample)",
            dateOfBirth = "2018-09-21",
            gender = GenderOption.FEMALE,
            classId = "cls-3",
            className = "3rd",
            sectionId = "sec-cls-3-b",
            sectionName = "B",
            academicYearId = "ay-sample-2026",
            academicYearName = "2026-2027 (Sample)",
            admissionDate = "2026-06-02",
            photoUrl = null,
            parentName = "Mrs. Meera Kulkarni (Sample)",
            parentMobile = "+91 90000 00001",
            address = "12 Sample Residency, Vidya Nagar",
            emergencyContact = "+91 90000 00099",
            previousSchool = "",
            isArchived = false,
        ),
        StudentRecord(
            id = "stu-sample-3",
            admissionNumber = "IEMHS-2026-0003",
            fullName = "Rohan Verma (Sample)",
            dateOfBirth = "2013-02-11",
            gender = GenderOption.MALE,
            classId = "cls-8",
            className = "8th",
            sectionId = "sec-cls-8-a",
            sectionName = "A",
            academicYearId = "ay-sample-2026",
            academicYearName = "2026-2027 (Sample)",
            admissionDate = "2026-06-03",
            photoUrl = null,
            parentName = "Mr. Rajesh Verma (Sample)",
            parentMobile = "+91 90000 00002",
            address = "44 Sample Enclave, Station Road",
            emergencyContact = "+91 90000 00098",
            previousSchool = "Model Sample High",
            isArchived = false,
        ),
        StudentRecord(
            id = "stu-sample-4",
            admissionNumber = "IEMHS-2026-0004",
            fullName = "Sana Sheikh (Sample)",
            dateOfBirth = "2022-03-08",
            gender = GenderOption.FEMALE,
            classId = "cls-nur",
            className = "Nursery",
            sectionId = "sec-cls-nur-a",
            sectionName = "A",
            academicYearId = "ay-sample-2026",
            academicYearName = "2026-2027 (Sample)",
            admissionDate = "2026-06-04",
            photoUrl = null,
            parentName = "Mr. Imran Sheikh (Sample)",
            parentMobile = "+91 90000 00003",
            address = "9 Sample Garden Lane",
            emergencyContact = "+91 90000 00097",
            previousSchool = "",
            isArchived = false,
        ),
    )

    private val academicHistory = mutableListOf(
        StudentAcademicHistoryItem("hist-1", "stu-sample-1", "ay-sample-2026", "2026-2027 (Sample)", "6th", "A", "enrolled", "Initial Phase 2 enrollment"),
        StudentAcademicHistoryItem("hist-2", "stu-sample-2", "ay-sample-2026", "2026-2027 (Sample)", "3rd", "B", "enrolled", "Initial Phase 2 enrollment"),
        StudentAcademicHistoryItem("hist-3", "stu-sample-3", "ay-sample-2026", "2026-2027 (Sample)", "8th", "A", "enrolled", "Initial Phase 2 enrollment"),
        StudentAcademicHistoryItem("hist-4", "stu-sample-4", "ay-sample-2026", "2026-2027 (Sample)", "Nursery", "A", "enrolled", "Initial Phase 2 enrollment"),
    )

    private val teachers = mutableListOf(
        TeacherRecord(
            id = "tch-1",
            teacherCode = "TCH-SAMPLE-01",
            fullName = "Mr. Karthik Nair (Sample)",
            contactNumber = "+91 90000 10001",
            email = "teacher@idealschool.example",
            address = "18 Faculty Quarters",
            qualification = "M.Sc., B.Ed.",
            joiningDate = "2024-06-01",
            accountStatus = TeacherAccountStatus.ACTIVE,
        ),
        TeacherRecord(
            id = "tch-2",
            teacherCode = "TCH-SAMPLE-02",
            fullName = "Ms. Priya Sharma (Sample)",
            contactNumber = "+91 90000 10002",
            email = "priya.sample@idealschool.example",
            address = "24 College Road",
            qualification = "M.A. English, B.Ed.",
            joiningDate = "2023-07-10",
            accountStatus = TeacherAccountStatus.ACTIVE,
        ),
    )

    private val teacherAssignments = mutableListOf(
        TeacherAssignmentRecord(
            id = "ta-1",
            teacherId = "tch-1",
            academicYearId = "ay-sample-2026",
            academicYearName = "2026-2027 (Sample)",
            classId = "cls-8",
            className = "8th",
            sectionId = "sec-cls-8-a",
            sectionName = "A",
            subjectId = "sub-math",
            subjectName = "Mathematics",
            isClassTeacher = true,
        ),
        TeacherAssignmentRecord(
            id = "ta-2",
            teacherId = "tch-2",
            academicYearId = "ay-sample-2026",
            academicYearName = "2026-2027 (Sample)",
            classId = "cls-6",
            className = "6th",
            sectionId = "sec-cls-6-a",
            sectionName = "A",
            subjectId = "sub-eng",
            subjectName = "English",
            isClassTeacher = true,
        ),
    )

    private val parentLinks = mutableListOf(
        ParentChildLink("lnk-1", "stu-sample-1", "IEMHS-2026-0001", "Aarav Kulkarni (Sample)", "6th", "A", ParentRelationship.MOTHER, true),
        ParentChildLink("lnk-2", "stu-sample-2", "IEMHS-2026-0002", "Diya Kulkarni (Sample)", "3rd", "B", ParentRelationship.MOTHER, true),
        ParentChildLink("lnk-3", "stu-sample-3", "IEMHS-2026-0003", "Rohan Verma (Sample)", "8th", "A", ParentRelationship.FATHER, true),
    )
    private val linkOwnerMap = mutableMapOf(
        "lnk-1" to "par-1",
        "lnk-2" to "par-1",
        "lnk-3" to "par-2",
    )

    private val transferCertificates = mutableListOf<com.example.domain.model.TransferCertificateRecord>()

    fun snapshot(): ManagementDirectoryState {
        val tcByStudent = transferCertificates.associateBy { it.studentId }
        val enrichedStudents = students.map { stu ->
            stu.copy(transferCertificate = tcByStudent[stu.id])
        }
        val enrichedTeachers = teachers.map { t ->
            t.copy(assignments = teacherAssignments.filter { it.teacherId == t.id })
        }
        val enrichedParents = parents.map { p ->
            val links = parentLinks.filter { linkOwnerMap[it.linkId] == p.id }
            p.copy(linkedStudents = links)
        }
        return ManagementDirectoryState(
            academicYears = academicYears.toList(),
            classes = classes.sortedBy { it.displayOrder },
            sections = sections.toList(),
            subjects = subjects.toList(),
            students = enrichedStudents,
            teachers = enrichedTeachers,
            parents = enrichedParents,
            transferCertificates = transferCertificates.toList(),
        )
    }

    fun saveStudent(draft: StudentDraft): StudentRecord {
        val cls = classes.first { it.id == draft.classId }
        val sec = sections.first { it.id == draft.sectionId }
        val ay = academicYears.first { it.id == draft.academicYearId }

        val existingIndex = students.indexOfFirst { it.id == draft.id }
        return if (existingIndex >= 0) {
            val updated = students[existingIndex].copy(
                admissionNumber = draft.admissionNumber.trim(),
                fullName = draft.fullName.trim(),
                dateOfBirth = draft.dateOfBirth.trim(),
                gender = draft.gender,
                classId = cls.id,
                className = cls.name,
                sectionId = sec.id,
                sectionName = sec.name,
                academicYearId = ay.id,
                academicYearName = ay.name,
                admissionDate = draft.admissionDate.trim(),
                photoUrl = draft.photoUrl,
                parentName = draft.parentName.trim(),
                parentMobile = draft.parentMobile.trim(),
                address = draft.address.trim(),
                emergencyContact = draft.emergencyContact.trim(),
                previousSchool = draft.previousSchool.trim(),
            )
            students[existingIndex] = updated
            updated
        } else {
            val newId = "stu-${UUID.randomUUID().toString().take(8)}"
            val created = StudentRecord(
                id = newId,
                admissionNumber = draft.admissionNumber.trim(),
                fullName = draft.fullName.trim(),
                dateOfBirth = draft.dateOfBirth.trim(),
                gender = draft.gender,
                classId = cls.id,
                className = cls.name,
                sectionId = sec.id,
                sectionName = sec.name,
                academicYearId = ay.id,
                academicYearName = ay.name,
                admissionDate = draft.admissionDate.trim(),
                photoUrl = draft.photoUrl,
                parentName = draft.parentName.trim(),
                parentMobile = draft.parentMobile.trim(),
                address = draft.address.trim(),
                emergencyContact = draft.emergencyContact.trim(),
                previousSchool = draft.previousSchool.trim(),
                isArchived = false,
            )
            students.add(0, created)
            academicHistory.add(
                0,
                StudentAcademicHistoryItem(
                    id = "hist-${UUID.randomUUID().toString().take(8)}",
                    studentId = newId,
                    academicYearId = ay.id,
                    academicYearName = ay.name,
                    className = cls.name,
                    sectionName = sec.name,
                    status = "enrolled",
                    remarks = "Admission recorded",
                ),
            )
            if (draft.parentName.isNotBlank() && draft.parentMobile.isNotBlank()) {
                val existingParent = parents.firstOrNull {
                    it.mobileNumber.equals(draft.parentMobile.trim(), ignoreCase = true)
                }
                val parentId = existingParent?.id ?: run {
                    val pId = "par-${UUID.randomUUID().toString().take(8)}"
                    parents.add(
                        ParentRecord(
                            id = pId,
                            fullName = draft.parentName.trim(),
                            mobileNumber = draft.parentMobile.trim(),
                            email = "",
                            address = draft.address.trim(),
                            emergencyContact = draft.emergencyContact.trim(),
                        )
                    )
                    pId
                }
                val linkId = "lnk-${UUID.randomUUID().toString().take(8)}"
                parentLinks.add(
                    ParentChildLink(
                        linkId = linkId,
                        studentId = newId,
                        admissionNumber = created.admissionNumber,
                        studentName = created.fullName,
                        className = cls.name,
                        sectionName = sec.name,
                        relationship = ParentRelationship.GUARDIAN,
                        isPrimary = true,
                    )
                )
                linkOwnerMap[linkId] = parentId
            }
            created
        }
    }

    fun setStudentArchived(studentId: String, archived: Boolean) {
        val idx = students.indexOfFirst { it.id == studentId }
        if (idx >= 0) {
            val current = students[idx]
            val nextStatus = when {
                archived && current.status == com.example.domain.model.StudentStatus.TRANSFERRED ->
                    com.example.domain.model.StudentStatus.TRANSFERRED
                archived -> com.example.domain.model.StudentStatus.ARCHIVED
                else -> com.example.domain.model.StudentStatus.ACTIVE
            }
            students[idx] = current.copy(isArchived = archived, status = nextStatus)
            Phase5And6SandboxStore.recordExternalAudit(
                action = "${if (archived) "Archived" else "Restored"} student ${current.fullName} (${current.admissionNumber})",
                entityType = "students",
            )
        }
    }

    fun generateNextTcNumber(): String {
        val year = java.text.SimpleDateFormat("yyyy", java.util.Locale.US).format(java.util.Date())
        val prefix = "TC-IEMHS-$year-"
        val maxSeq = transferCertificates.mapNotNull { tc ->
            if (tc.tcNumber.startsWith(prefix)) tc.tcNumber.removePrefix(prefix).toIntOrNull() else null
        }.maxOrNull() ?: 0
        return prefix + String.format(java.util.Locale.US, "%04d", maxSeq + 1)
    }

    fun issueTransferCertificate(
        draft: com.example.domain.model.TransferCertificateDraft,
        principalName: String,
    ): Result<com.example.domain.model.TransferCertificateRecord> {
        val idx = students.indexOfFirst { it.id == draft.studentId }
        if (idx < 0) return Result.failure(IllegalArgumentException("Student record not found."))
        val student = students[idx]
        if (student.status == com.example.domain.model.StudentStatus.TRANSFERRED) {
            return Result.failure(IllegalStateException("Transfer Certificate has already been issued for ${student.fullName}."))
        }
        val cleanTcNo = draft.tcNumber.trim()
        if (cleanTcNo.isBlank() || draft.issueDate.isBlank() || draft.leavingDate.isBlank() || draft.reasonForLeaving.isBlank()) {
            return Result.failure(IllegalArgumentException("TC Number, issue date, leaving date, and reason for leaving are required."))
        }
        if (transferCertificates.any { it.tcNumber.equals(cleanTcNo, ignoreCase = true) }) {
            return Result.failure(IllegalArgumentException("TC Number $cleanTcNo is already assigned to another student."))
        }

        val feeSnap = Phase5And6SandboxStore.feeSnapshotForStudents(setOf(student.id))
        val feeCleared = feeSnap.accounts.all { it.pendingInr <= 0.01 }
        val nowLabel = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(java.util.Date())

        val tcRecord = com.example.domain.model.TransferCertificateRecord(
            id = "tc-${UUID.randomUUID().toString().take(8)}",
            studentId = student.id,
            admissionNumber = student.admissionNumber,
            studentName = student.fullName,
            dateOfBirth = student.dateOfBirth,
            genderLabel = student.gender.label,
            parentName = student.parentName,
            className = student.className,
            sectionName = student.sectionName,
            academicYearName = student.academicYearName,
            admissionDate = student.admissionDate,
            tcNumber = cleanTcNo,
            issueDate = draft.issueDate.trim(),
            leavingDate = draft.leavingDate.trim(),
            reasonForLeaving = draft.reasonForLeaving.trim(),
            conduct = draft.conduct.trim().ifBlank { "Good" },
            remarks = draft.remarks.trim(),
            feeCleared = feeCleared,
            principalNameSnapshot = principalName.trim().ifBlank { Phase5And6SandboxStore.getSchoolSettings().principalName },
            createdAtLabel = nowLabel,
        )

        transferCertificates.add(0, tcRecord)
        // Soft-archive & mark Transferred; NEVER hard-delete student or historical records
        students[idx] = student.copy(
            isArchived = true,
            status = com.example.domain.model.StudentStatus.TRANSFERRED,
            transferCertificate = tcRecord,
        )

        academicHistory.add(
            0,
            StudentAcademicHistoryItem(
                id = "hist-${UUID.randomUUID().toString().take(8)}",
                studentId = student.id,
                academicYearId = student.academicYearId,
                academicYearName = student.academicYearName,
                className = student.className,
                sectionName = student.sectionName,
                status = "transferred",
                remarks = "TC $cleanTcNo issued on ${tcRecord.issueDate} (Leaving: ${tcRecord.leavingDate}) — ${tcRecord.reasonForLeaving}",
            ),
        )

        Phase5And6SandboxStore.recordExternalAudit(
            action = "Issued TC $cleanTcNo for ${student.fullName} (${student.admissionNumber}) — status set to Transferred",
            entityType = "transfer_certificates",
        )
        return Result.success(tcRecord)
    }

    fun getStudentHistoricalSnapshot(studentId: String): com.example.domain.model.StudentHistoricalSnapshot {
        val history = getStudentHistory(studentId)
        val attRecords = Phase3SandboxStore.getStudentAttendanceHistory(studentId)
        val presentOrLate = attRecords.count {
            it.status == com.example.domain.model.AttendanceStatus.PRESENT ||
                it.status == com.example.domain.model.AttendanceStatus.LATE
        }
        val attPct = if (attRecords.isEmpty()) 0.0 else (presentOrLate * 100.0) / attRecords.size

        val feeSnap = Phase5And6SandboxStore.feeSnapshotForStudents(setOf(studentId))
        val feeAcct = feeSnap.accounts.firstOrNull { it.studentId == studentId }
        val payments = feeSnap.payments.filter { it.studentId == studentId }
        val tc = transferCertificates.firstOrNull { it.studentId == studentId }
        val stu = students.firstOrNull { it.id == studentId }
        val examSummaries = if (stu != null) {
            val profile = com.example.domain.model.ParentChildProfile(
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
            Phase4SandboxStore.getExamResultsForChild(profile).map { exam ->
                "${exam.examinationName}: ${"%.1f".format(java.util.Locale.US, exam.totalObtained)}/${exam.totalMax.toInt()} (${"%.1f%%".format(java.util.Locale.US, exam.overallPercentage)})"
            }
        } else emptyList()

        return com.example.domain.model.StudentHistoricalSnapshot(
            studentId = studentId,
            academicHistory = history,
            totalAttendanceDays = attRecords.size,
            presentOrLateDays = presentOrLate,
            attendancePercentage = attPct,
            examSummaries = examSummaries,
            feeAccount = feeAcct,
            payments = payments,
            transferCertificate = tc,
        )
    }

    fun promoteStudents(
        studentIds: List<String>,
        targetAcademicYearId: String,
        targetClassId: String,
        targetSectionId: String,
    ) {
        val ay = academicYears.first { it.id == targetAcademicYearId }
        val cls = classes.first { it.id == targetClassId }
        val sec = sections.first { it.id == targetSectionId }

        studentIds.forEach { sid ->
            val idx = students.indexOfFirst { it.id == sid }
            if (idx >= 0) {
                val prev = students[idx]
                if (!prev.isActiveEnrollment) return@forEach
                val prevHistIdx = academicHistory.indexOfFirst {
                    it.studentId == sid && it.academicYearId == prev.academicYearId
                }
                if (prevHistIdx >= 0) {
                    academicHistory[prevHistIdx] = academicHistory[prevHistIdx].copy(
                        status = "promoted",
                        remarks = "Promoted from ${prev.className}-${prev.sectionName} to ${cls.name}-${sec.name}",
                    )
                }
                academicHistory.removeAll { it.studentId == sid && it.academicYearId == ay.id }
                academicHistory.add(
                    0,
                    StudentAcademicHistoryItem(
                        id = "hist-${UUID.randomUUID().toString().take(8)}",
                        studentId = sid,
                        academicYearId = ay.id,
                        academicYearName = ay.name,
                        className = cls.name,
                        sectionName = sec.name,
                        status = "enrolled",
                        remarks = "Promoted from ${prev.academicYearName}",
                    ),
                )
                students[idx] = prev.copy(
                    classId = cls.id,
                    className = cls.name,
                    sectionId = sec.id,
                    sectionName = sec.name,
                    academicYearId = ay.id,
                    academicYearName = ay.name,
                )
            }
        }
    }

    fun getStudentHistory(studentId: String): List<StudentAcademicHistoryItem> =
        academicHistory.filter { it.studentId == studentId }

    fun saveTeacher(draft: TeacherDraft): TeacherRecord {
        val idx = teachers.indexOfFirst { it.id == draft.id }
        return if (idx >= 0) {
            val updated = teachers[idx].copy(
                teacherCode = draft.teacherCode.trim(),
                fullName = draft.fullName.trim(),
                contactNumber = draft.contactNumber.trim(),
                email = draft.email.trim(),
                address = draft.address.trim(),
                qualification = draft.qualification.trim(),
                joiningDate = draft.joiningDate.trim(),
                accountStatus = draft.accountStatus,
            )
            teachers[idx] = updated
            updated
        } else {
            val created = TeacherRecord(
                id = "tch-${UUID.randomUUID().toString().take(8)}",
                teacherCode = draft.teacherCode.trim(),
                fullName = draft.fullName.trim(),
                contactNumber = draft.contactNumber.trim(),
                email = draft.email.trim(),
                address = draft.address.trim(),
                qualification = draft.qualification.trim(),
                joiningDate = draft.joiningDate.trim(),
                accountStatus = draft.accountStatus,
            )
            teachers.add(created)
            created
        }
    }

    fun assignTeacher(
        teacherId: String,
        academicYearId: String,
        classId: String,
        sectionId: String,
        subjectId: String,
        isClassTeacher: Boolean,
    ) {
        val duplicate = teacherAssignments.any {
            it.teacherId == teacherId &&
                it.academicYearId == academicYearId &&
                it.sectionId == sectionId &&
                it.subjectId == subjectId
        }
        if (duplicate) return

        val ay = academicYears.first { it.id == academicYearId }
        val cls = classes.first { it.id == classId }
        val sec = sections.first { it.id == sectionId }
        val sub = subjects.first { it.id == subjectId }

        teacherAssignments.add(
            TeacherAssignmentRecord(
                id = "ta-${UUID.randomUUID().toString().take(8)}",
                teacherId = teacherId,
                academicYearId = ay.id,
                academicYearName = ay.name,
                classId = cls.id,
                className = cls.name,
                sectionId = sec.id,
                sectionName = sec.name,
                subjectId = sub.id,
                subjectName = sub.name,
                isClassTeacher = isClassTeacher,
            )
        )
    }

    fun removeTeacherAssignment(assignmentId: String) {
        teacherAssignments.removeAll { it.id == assignmentId }
    }

    fun saveParent(draft: ParentDraft): ParentRecord {
        val idx = parents.indexOfFirst { it.id == draft.id }
        return if (idx >= 0) {
            val updated = parents[idx].copy(
                fullName = draft.fullName.trim(),
                mobileNumber = draft.mobileNumber.trim(),
                email = draft.email.trim(),
                address = draft.address.trim(),
                emergencyContact = draft.emergencyContact.trim(),
            )
            parents[idx] = updated
            updated
        } else {
            val created = ParentRecord(
                id = "par-${UUID.randomUUID().toString().take(8)}",
                fullName = draft.fullName.trim(),
                mobileNumber = draft.mobileNumber.trim(),
                email = draft.email.trim(),
                address = draft.address.trim(),
                emergencyContact = draft.emergencyContact.trim(),
            )
            parents.add(created)
            created
        }
    }

    fun linkParentStudent(
        parentId: String,
        studentId: String,
        relationship: ParentRelationship,
        isPrimary: Boolean,
    ) {
        val alreadyLinked = parentLinks.any {
            linkOwnerMap[it.linkId] == parentId && it.studentId == studentId
        }
        if (alreadyLinked) return

        val stu = students.firstOrNull { it.id == studentId } ?: return
        val linkId = "lnk-${UUID.randomUUID().toString().take(8)}"
        parentLinks.add(
            ParentChildLink(
                linkId = linkId,
                studentId = stu.id,
                admissionNumber = stu.admissionNumber,
                studentName = stu.fullName,
                className = stu.className,
                sectionName = stu.sectionName,
                relationship = relationship,
                isPrimary = isPrimary,
            )
        )
        linkOwnerMap[linkId] = parentId
    }

    fun unlinkParentStudent(linkId: String) {
        parentLinks.removeAll { it.linkId == linkId }
        linkOwnerMap.remove(linkId)
    }

    fun createAcademicYear(name: String, startDate: String, endDate: String, activateNow: Boolean) {
        if (activateNow) {
            for (i in academicYears.indices) {
                academicYears[i] = academicYears[i].copy(isActive = false)
            }
        }
        academicYears.add(
            0,
            AcademicYearItem(
                id = "ay-${UUID.randomUUID().toString().take(8)}",
                name = name.trim(),
                startDate = startDate.trim(),
                endDate = endDate.trim(),
                isActive = activateNow,
            ),
        )
    }

    fun activateAcademicYear(academicYearId: String) {
        for (i in academicYears.indices) {
            academicYears[i] = academicYears[i].copy(isActive = academicYears[i].id == academicYearId)
        }
    }

    fun createClass(name: String, displayOrder: Int) {
        if (classes.any { it.name.equals(name.trim(), ignoreCase = true) }) return
        classes.add(
            SchoolClassItem(
                id = "cls-${UUID.randomUUID().toString().take(8)}",
                name = name.trim(),
                displayOrder = displayOrder,
            )
        )
    }

    fun createSection(classId: String, name: String, capacity: Int?) {
        val cls = classes.firstOrNull { it.id == classId } ?: return
        if (sections.any { it.classId == classId && it.name.equals(name.trim(), ignoreCase = true) }) return
        sections.add(
            SectionItem(
                id = "sec-${UUID.randomUUID().toString().take(8)}",
                classId = classId,
                className = cls.name,
                name = name.trim().uppercase(),
                capacity = capacity,
            )
        )
    }

    fun createSubject(code: String, name: String, description: String) {
        if (subjects.any { it.code.equals(code.trim(), ignoreCase = true) }) return
        subjects.add(
            SubjectItem(
                id = "sub-${UUID.randomUUID().toString().take(8)}",
                code = code.trim().uppercase(),
                name = name.trim(),
                description = description.trim(),
            )
        )
    }
}
