package com.example.data.repository

import com.example.core.config.SupabaseConfig
import com.example.data.remote.AcademicYearActivePatchDto
import com.example.data.remote.AcademicYearCreateDto
import com.example.data.remote.AuditLogCreateDto
import com.example.data.remote.ParentStudentCreateDto
import com.example.data.remote.ParentUpsertDto
import com.example.data.remote.SchoolClassUpsertDto
import com.example.data.remote.SectionCreateDto
import com.example.data.remote.StudentAcademicRecordCreateDto
import com.example.data.remote.StudentArchivePatchDto
import com.example.data.remote.StudentFullDto
import com.example.data.remote.StudentPromotionPatchDto
import com.example.data.remote.StudentTransferPatchDto
import com.example.data.remote.StudentUpsertDto
import com.example.data.remote.SubjectCreateDto
import com.example.data.remote.SupabasePhase2Api
import com.example.data.remote.SupabasePhase2ClientFactory
import com.example.data.remote.TeacherAssignmentCreateDto
import com.example.data.remote.TeacherUpsertDto
import com.example.data.remote.TransferCertificateCreateDto
import com.example.data.sandbox.Phase2SandboxStore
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
import com.example.domain.model.StudentHistoricalSnapshot
import com.example.domain.model.StudentRecord
import com.example.domain.model.StudentStatus
import com.example.domain.model.SubjectItem
import com.example.domain.model.TeacherAccountStatus
import com.example.domain.model.TeacherAssignmentRecord
import com.example.domain.model.TeacherDraft
import com.example.domain.model.TeacherRecord
import com.example.domain.model.TransferCertificateDraft
import com.example.domain.model.TransferCertificateRecord
import com.example.domain.model.UserSession
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class Phase2ManagementRepository(
    private val api: SupabasePhase2Api? = SupabasePhase2ClientFactory.create(),
) {

    private fun isLive(session: UserSession): Boolean =
        !session.isSandbox && SupabaseConfig.isConfigured && api != null

    fun generateUniqueAdmissionNumber(existingStudents: List<StudentRecord>): String {
        val year = SimpleDateFormat("yyyy", Locale.US).format(Date())
        val prefix = "IEMHS-$year-"
        val maxSeq = existingStudents
            .mapNotNull { stu ->
                if (stu.admissionNumber.startsWith(prefix)) {
                    stu.admissionNumber.removePrefix(prefix).toIntOrNull()
                } else {
                    null
                }
            }
            .maxOrNull() ?: 0
        return prefix + String.format(Locale.US, "%04d", maxSeq + 1)
    }

    fun generateNextTcNumber(existingTcs: List<TransferCertificateRecord>): String {
        val year = SimpleDateFormat("yyyy", Locale.US).format(Date())
        val prefix = "TC-IEMHS-$year-"
        val maxSeq = existingTcs.mapNotNull { tc ->
            if (tc.tcNumber.startsWith(prefix)) tc.tcNumber.removePrefix(prefix).toIntOrNull() else null
        }.maxOrNull() ?: 0
        return prefix + String.format(Locale.US, "%04d", maxSeq + 1)
    }

    suspend fun loadDirectory(session: UserSession): Result<ManagementDirectoryState> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            return Result.success(Phase2SandboxStore.snapshot())
        }

        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val years = liveApi.listAcademicYears(bearer).body().orEmpty().map {
                AcademicYearItem(it.id, it.name, it.startDate, it.endDate, it.isActive)
            }
            val classes = liveApi.listClasses(bearer).body().orEmpty().map {
                SchoolClassItem(it.id, it.name, it.displayOrder)
            }
            val sections = liveApi.listSections(bearer).body().orEmpty().map {
                SectionItem(it.id, it.classId, it.classInfo?.name ?: "", it.name, it.capacity)
            }
            val subjects = liveApi.listSubjects(bearer).body().orEmpty().map {
                SubjectItem(it.id, it.code, it.name, it.description.orEmpty())
            }
            val rawParents = liveApi.listParents(bearer).body().orEmpty()
            val rawParentLinks = liveApi.listAllParentStudents(bearer).body().orEmpty()

            val linksByParent = rawParentLinks.groupBy { it.parentId }
            val linksByStudent = rawParentLinks.groupBy { it.studentId }
            val parentById = rawParents.associateBy { it.id }

            val parents = rawParents.map { p ->
                val childLinks = linksByParent[p.id].orEmpty().mapNotNull { link ->
                    val s = link.student ?: return@mapNotNull null
                    ParentChildLink(
                        linkId = link.id,
                        studentId = link.studentId,
                        admissionNumber = s.admissionNumber,
                        studentName = s.fullName,
                        className = s.classInfo?.name ?: "-",
                        sectionName = s.sectionInfo?.name ?: "-",
                        relationship = ParentRelationship.fromDb(link.relationship),
                        isPrimary = link.isPrimary,
                    )
                }
                ParentRecord(
                    id = p.id,
                    fullName = p.fullName,
                    mobileNumber = p.mobileNumber,
                    email = p.email.orEmpty(),
                    address = p.address.orEmpty(),
                    emergencyContact = p.emergencyContact.orEmpty(),
                    linkedStudents = childLinks,
                )
            }

            val rawStudents = liveApi.listStudents(bearer).body().orEmpty()
            val rawTcs = runCatching { liveApi.listTransferCertificates(bearer).body().orEmpty() }.getOrDefault(emptyList())
            val studentById = rawStudents.associateBy { it.id }

            val transferCertificates = rawTcs.map { tc ->
                val stu = studentById[tc.studentId]
                val primaryLink = linksByStudent[tc.studentId]?.firstOrNull()
                val primaryParent = primaryLink?.let { parentById[it.parentId] }
                TransferCertificateRecord(
                    id = tc.id,
                    studentId = tc.studentId,
                    admissionNumber = stu?.admissionNumber.orEmpty(),
                    studentName = stu?.fullName.orEmpty(),
                    dateOfBirth = stu?.dateOfBirth.orEmpty(),
                    genderLabel = GenderOption.fromDb(stu?.gender ?: "other").label,
                    parentName = primaryParent?.fullName.orEmpty(),
                    className = stu?.classInfo?.name.orEmpty(),
                    sectionName = stu?.sectionInfo?.name.orEmpty(),
                    academicYearName = stu?.academicYearInfo?.name.orEmpty(),
                    admissionDate = stu?.admissionDate.orEmpty(),
                    tcNumber = tc.tcNumber,
                    issueDate = tc.issueDate,
                    leavingDate = tc.leavingDate,
                    reasonForLeaving = tc.reasonForLeaving,
                    conduct = tc.conduct?.ifBlank { "Good" } ?: "Good",
                    remarks = tc.remarks.orEmpty(),
                    feeCleared = tc.feeCleared,
                    principalNameSnapshot = tc.principalNameSnapshot?.ifBlank { "Principal" } ?: "Principal",
                    createdAtLabel = tc.createdAt?.take(16)?.replace('T', ' ').orEmpty(),
                )
            }
            val tcByStudent = transferCertificates.associateBy { it.studentId }

            val students = rawStudents.map { s ->
                val primaryLink = linksByStudent[s.id]?.firstOrNull()
                val primaryParent = primaryLink?.let { parentById[it.parentId] }
                s.toDomain(
                    parentName = primaryParent?.fullName.orEmpty(),
                    parentMobile = primaryParent?.mobileNumber.orEmpty(),
                    transferCertificate = tcByStudent[s.id],
                )
            }

            val rawAssignments = liveApi.listAllTeacherAssignments(bearer).body().orEmpty()
            val assignmentsByTeacher = rawAssignments.groupBy { it.teacherId }

            val teachers = liveApi.listTeachers(bearer).body().orEmpty().map { t ->
                val tAssignments = assignmentsByTeacher[t.id].orEmpty().map { a ->
                    TeacherAssignmentRecord(
                        id = a.id,
                        teacherId = a.teacherId,
                        academicYearId = a.academicYearId,
                        academicYearName = a.academicYearInfo?.name.orEmpty(),
                        classId = a.classId,
                        className = a.classInfo?.name.orEmpty(),
                        sectionId = a.sectionId,
                        sectionName = a.sectionInfo?.name.orEmpty(),
                        subjectId = a.subjectId,
                        subjectName = a.subjectInfo?.name.orEmpty(),
                        isClassTeacher = a.isClassTeacher,
                    )
                }
                TeacherRecord(
                    id = t.id,
                    teacherCode = t.teacherCode,
                    fullName = t.fullName,
                    contactNumber = t.contactNumber,
                    email = t.email,
                    address = t.address.orEmpty(),
                    qualification = t.qualification.orEmpty(),
                    joiningDate = t.joiningDate,
                    accountStatus = TeacherAccountStatus.fromDb(t.accountStatus),
                    assignments = tAssignments,
                )
            }

            ManagementDirectoryState(
                academicYears = years,
                classes = classes,
                sections = sections,
                subjects = subjects,
                students = students,
                teachers = teachers,
                parents = parents,
                transferCertificates = transferCertificates,
            )
        }
    }

    suspend fun saveStudent(session: UserSession, draft: StudentDraft): Result<Unit> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase2SandboxStore.saveStudent(draft)
            return Result.success(Unit)
        }

        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val payload = StudentUpsertDto(
                admissionNumber = draft.admissionNumber.trim(),
                fullName = draft.fullName.trim(),
                dateOfBirth = draft.dateOfBirth.trim(),
                gender = draft.gender.dbValue,
                classId = draft.classId,
                sectionId = draft.sectionId,
                academicYearId = draft.academicYearId,
                admissionDate = draft.admissionDate.trim(),
                photoUrl = draft.photoUrl,
                address = draft.address.trim(),
                emergencyContact = draft.emergencyContact.trim(),
                previousSchool = draft.previousSchool.trim().ifBlank { null },
            )
            if (draft.id == null) {
                val created = liveApi.createStudent(bearer, body = payload).body()?.firstOrNull()
                    ?: error("Failed to create student record in Supabase.")
                liveApi.createStudentAcademicRecord(
                    bearer,
                    body = StudentAcademicRecordCreateDto(
                        studentId = created.id,
                        academicYearId = draft.academicYearId,
                        classId = draft.classId,
                        sectionId = draft.sectionId,
                        status = "enrolled",
                        remarks = "Admission recorded",
                    ),
                )
                if (draft.parentName.isNotBlank() && draft.parentMobile.isNotBlank()) {
                    val createdParent = liveApi.createParent(
                        bearer,
                        body = ParentUpsertDto(
                            fullName = draft.parentName.trim(),
                            mobileNumber = draft.parentMobile.trim(),
                            address = draft.address.trim(),
                            emergencyContact = draft.emergencyContact.trim(),
                        ),
                    ).body()?.firstOrNull()
                    if (createdParent != null) {
                        liveApi.createParentStudentLink(
                            bearer,
                            body = ParentStudentCreateDto(
                                parentId = createdParent.id,
                                studentId = created.id,
                                relationship = ParentRelationship.GUARDIAN.dbValue,
                                isPrimary = true,
                            ),
                        )
                    }
                }
                logAudit(liveApi, bearer, session.userId, "STUDENT_ADMITTED", "students", created.id)
            } else {
                val updated = liveApi.updateStudent(bearer, idFilter = "eq.${draft.id}", body = payload)
                if (!updated.isSuccessful) error("Failed to update student record.")
                logAudit(liveApi, bearer, session.userId, "STUDENT_UPDATED", "students", draft.id)
            }
        }
    }

    suspend fun setStudentArchived(session: UserSession, studentId: String, archived: Boolean): Result<Unit> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase2SandboxStore.setStudentArchived(studentId, archived)
            return Result.success(Unit)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val resp = liveApi.archiveStudent(bearer, idFilter = "eq.$studentId", body = StudentArchivePatchDto(archived))
            if (!resp.isSuccessful) error("Unable to update archive status.")
            logAudit(
                liveApi,
                bearer,
                session.userId,
                if (archived) "STUDENT_ARCHIVED" else "STUDENT_RESTORED",
                "students",
                studentId,
            )
        }
    }

    suspend fun promoteStudents(
        session: UserSession,
        studentsToPromote: List<StudentRecord>,
        targetAcademicYearId: String,
        targetClassId: String,
        targetSectionId: String,
    ): Result<Unit> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase2SandboxStore.promoteStudents(
                studentsToPromote.map { it.id },
                targetAcademicYearId,
                targetClassId,
                targetSectionId,
            )
            return Result.success(Unit)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            studentsToPromote.forEach { stu ->
                liveApi.createStudentAcademicRecord(
                    bearer,
                    body = StudentAcademicRecordCreateDto(
                        studentId = stu.id,
                        academicYearId = stu.academicYearId,
                        classId = stu.classId,
                        sectionId = stu.sectionId,
                        status = "promoted",
                        remarks = "Promoted to next academic year",
                    ),
                )
                liveApi.createStudentAcademicRecord(
                    bearer,
                    body = StudentAcademicRecordCreateDto(
                        studentId = stu.id,
                        academicYearId = targetAcademicYearId,
                        classId = targetClassId,
                        sectionId = targetSectionId,
                        status = "enrolled",
                        remarks = "Promoted from ${stu.className}-${stu.sectionName}",
                    ),
                )
                liveApi.promoteStudent(
                    bearer,
                    idFilter = "eq.${stu.id}",
                    body = StudentPromotionPatchDto(
                        classId = targetClassId,
                        sectionId = targetSectionId,
                        academicYearId = targetAcademicYearId,
                    ),
                )
                logAudit(liveApi, bearer, session.userId, "STUDENT_PROMOTED", "students", stu.id)
            }
        }
    }

    suspend fun loadStudentHistory(session: UserSession, studentId: String): Result<List<StudentAcademicHistoryItem>> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            return Result.success(Phase2SandboxStore.getStudentHistory(studentId))
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            liveApi.listStudentAcademicRecords(bearer, "eq.$studentId").body().orEmpty().map {
                StudentAcademicHistoryItem(
                    id = it.id,
                    studentId = it.studentId,
                    academicYearId = it.academicYearId,
                    academicYearName = it.academicYearInfo?.name ?: "-",
                    className = it.classInfo?.name ?: "-",
                    sectionName = it.sectionInfo?.name ?: "-",
                    status = it.status,
                    remarks = it.remarks.orEmpty(),
                )
            }
        }
    }

    suspend fun loadStudentHistoricalSnapshot(
        session: UserSession,
        student: StudentRecord,
    ): Result<StudentHistoricalSnapshot> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            return Result.success(Phase2SandboxStore.getStudentHistoricalSnapshot(student.id))
        }
        return runCatching {
            val history = loadStudentHistory(session, student.id).getOrDefault(emptyList())
            StudentHistoricalSnapshot(
                studentId = student.id,
                academicHistory = history,
                totalAttendanceDays = 0,
                presentOrLateDays = 0,
                attendancePercentage = 0.0,
                examSummaries = emptyList(),
                feeAccount = null,
                payments = emptyList(),
                transferCertificate = student.transferCertificate,
            )
        }
    }

    suspend fun issueTransferCertificate(
        session: UserSession,
        draft: TransferCertificateDraft,
        student: StudentRecord,
        principalName: String,
    ): Result<TransferCertificateRecord> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            return Phase2SandboxStore.issueTransferCertificate(draft, principalName)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val cleanTcNo = draft.tcNumber.trim()
            if (cleanTcNo.isBlank() || draft.issueDate.isBlank() || draft.leavingDate.isBlank() || draft.reasonForLeaving.isBlank()) {
                error("TC Number, issue date, leaving date, and reason for leaving are required.")
            }
            val createdResp = liveApi.createTransferCertificate(
                bearer,
                body = TransferCertificateCreateDto(
                    studentId = student.id,
                    tcNumber = cleanTcNo,
                    issueDate = draft.issueDate.trim(),
                    leavingDate = draft.leavingDate.trim(),
                    reasonForLeaving = draft.reasonForLeaving.trim(),
                    conduct = draft.conduct.trim().ifBlank { "Good" },
                    remarks = draft.remarks.trim().ifBlank { null },
                    feeCleared = true,
                    principalNameSnapshot = principalName.trim().ifBlank { "Principal" },
                    issuedBy = session.userId,
                ),
            )
            if (!createdResp.isSuccessful) {
                error("Unable to issue Transfer Certificate (verify TC number is unique).")
            }
            val dto = createdResp.body()?.firstOrNull() ?: error("Transfer Certificate record was not returned.")

            val patchResp = liveApi.markStudentTransferred(
                bearer,
                idFilter = "eq.${student.id}",
                body = StudentTransferPatchDto(status = "transferred", isArchived = true),
            )
            if (!patchResp.isSuccessful) error("TC created, but failed to update student status to Transferred.")

            runCatching {
                liveApi.createStudentAcademicRecord(
                    bearer,
                    body = StudentAcademicRecordCreateDto(
                        studentId = student.id,
                        academicYearId = student.academicYearId,
                        classId = student.classId,
                        sectionId = student.sectionId,
                        status = "transferred",
                        remarks = "TC $cleanTcNo issued (${draft.leavingDate.trim()}) — ${draft.reasonForLeaving.trim()}",
                    ),
                )
            }
            logAudit(liveApi, bearer, session.userId, "STUDENT_TRANSFERRED_TC_ISSUED", "transfer_certificates", dto.id)

            TransferCertificateRecord(
                id = dto.id,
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
                tcNumber = dto.tcNumber,
                issueDate = dto.issueDate,
                leavingDate = dto.leavingDate,
                reasonForLeaving = dto.reasonForLeaving,
                conduct = dto.conduct?.ifBlank { "Good" } ?: "Good",
                remarks = dto.remarks.orEmpty(),
                feeCleared = dto.feeCleared,
                principalNameSnapshot = dto.principalNameSnapshot?.ifBlank { principalName } ?: principalName,
                createdAtLabel = dto.createdAt?.take(16)?.replace('T', ' ').orEmpty(),
            )
        }
    }

    suspend fun saveTeacher(session: UserSession, draft: TeacherDraft): Result<Unit> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase2SandboxStore.saveTeacher(draft)
            return Result.success(Unit)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val payload = TeacherUpsertDto(
                teacherCode = draft.teacherCode.trim(),
                fullName = draft.fullName.trim(),
                contactNumber = draft.contactNumber.trim(),
                email = draft.email.trim(),
                address = draft.address.trim().ifBlank { null },
                qualification = draft.qualification.trim().ifBlank { null },
                joiningDate = draft.joiningDate.trim(),
                accountStatus = draft.accountStatus.dbValue,
            )
            if (draft.id == null) {
                val created = liveApi.createTeacher(bearer, body = payload).body()?.firstOrNull()
                    ?: error("Failed to create teacher.")
                logAudit(liveApi, bearer, session.userId, "TEACHER_CREATED", "teachers", created.id)
            } else {
                val resp = liveApi.updateTeacher(bearer, idFilter = "eq.${draft.id}", body = payload)
                if (!resp.isSuccessful) error("Failed to update teacher.")
                logAudit(liveApi, bearer, session.userId, "TEACHER_UPDATED", "teachers", draft.id)
            }
        }
    }

    suspend fun assignTeacher(
        session: UserSession,
        teacherId: String,
        academicYearId: String,
        classId: String,
        sectionId: String,
        subjectId: String,
        isClassTeacher: Boolean,
    ): Result<Unit> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase2SandboxStore.assignTeacher(teacherId, academicYearId, classId, sectionId, subjectId, isClassTeacher)
            return Result.success(Unit)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val resp = liveApi.createTeacherAssignment(
                bearer,
                body = TeacherAssignmentCreateDto(
                    teacherId = teacherId,
                    academicYearId = academicYearId,
                    classId = classId,
                    sectionId = sectionId,
                    subjectId = subjectId,
                    isClassTeacher = isClassTeacher,
                ),
            )
            if (!resp.isSuccessful) error("Unable to assign teacher (check duplicate assignment).")
            logAudit(liveApi, bearer, session.userId, "TEACHER_ASSIGNED", "teacher_assignments", teacherId)
        }
    }

    suspend fun removeTeacherAssignment(session: UserSession, assignmentId: String): Result<Unit> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase2SandboxStore.removeTeacherAssignment(assignmentId)
            return Result.success(Unit)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val resp = liveApi.deleteTeacherAssignment(bearer, "eq.$assignmentId")
            if (!resp.isSuccessful) error("Unable to remove teacher assignment.")
        }
    }

    suspend fun saveParent(session: UserSession, draft: ParentDraft): Result<Unit> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase2SandboxStore.saveParent(draft)
            return Result.success(Unit)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val payload = ParentUpsertDto(
                fullName = draft.fullName.trim(),
                mobileNumber = draft.mobileNumber.trim(),
                email = draft.email.trim().ifBlank { null },
                address = draft.address.trim().ifBlank { null },
                emergencyContact = draft.emergencyContact.trim().ifBlank { null },
            )
            if (draft.id == null) {
                val created = liveApi.createParent(bearer, body = payload).body()?.firstOrNull()
                    ?: error("Failed to create parent record.")
                logAudit(liveApi, bearer, session.userId, "PARENT_CREATED", "parents", created.id)
            } else {
                val resp = liveApi.updateParent(bearer, idFilter = "eq.${draft.id}", body = payload)
                if (!resp.isSuccessful) error("Failed to update parent record.")
                logAudit(liveApi, bearer, session.userId, "PARENT_UPDATED", "parents", draft.id)
            }
        }
    }

    suspend fun linkParentToStudent(
        session: UserSession,
        parentId: String,
        studentId: String,
        relationship: ParentRelationship,
        isPrimary: Boolean,
    ): Result<Unit> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase2SandboxStore.linkParentStudent(parentId, studentId, relationship, isPrimary)
            return Result.success(Unit)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val resp = liveApi.createParentStudentLink(
                bearer,
                body = ParentStudentCreateDto(parentId, studentId, relationship.dbValue, isPrimary),
            )
            if (!resp.isSuccessful) error("Unable to link student to parent.")
        }
    }

    suspend fun unlinkParentFromStudent(session: UserSession, linkId: String): Result<Unit> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase2SandboxStore.unlinkParentStudent(linkId)
            return Result.success(Unit)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val resp = liveApi.deleteParentStudentLink(bearer, "eq.$linkId")
            if (!resp.isSuccessful) error("Unable to remove parent-student link.")
        }
    }

    suspend fun createAcademicYear(
        session: UserSession,
        name: String,
        startDate: String,
        endDate: String,
        activateNow: Boolean,
    ): Result<Unit> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase2SandboxStore.createAcademicYear(name, startDate, endDate, activateNow)
            return Result.success(Unit)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            if (activateNow) {
                liveApi.patchAcademicYears(bearer, idFilter = "neq.00000000-0000-0000-0000-000000000000", body = AcademicYearActivePatchDto(false))
            }
            val resp = liveApi.createAcademicYear(
                bearer,
                body = AcademicYearCreateDto(name.trim(), startDate.trim(), endDate.trim(), activateNow),
            )
            if (!resp.isSuccessful) error("Failed to create academic year.")
        }
    }

    suspend fun activateAcademicYear(session: UserSession, academicYearId: String): Result<Unit> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase2SandboxStore.activateAcademicYear(academicYearId)
            return Result.success(Unit)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            liveApi.patchAcademicYears(bearer, idFilter = "neq.$academicYearId", body = AcademicYearActivePatchDto(false))
            val resp = liveApi.patchAcademicYears(bearer, idFilter = "eq.$academicYearId", body = AcademicYearActivePatchDto(true))
            if (!resp.isSuccessful) error("Failed to activate academic year.")
        }
    }

    suspend fun createClass(session: UserSession, name: String, displayOrder: Int): Result<Unit> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase2SandboxStore.createClass(name, displayOrder)
            return Result.success(Unit)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val resp = liveApi.createClass(bearer, body = SchoolClassUpsertDto(name.trim(), displayOrder))
            if (!resp.isSuccessful) error("Failed to create class.")
        }
    }

    suspend fun createSection(session: UserSession, classId: String, name: String, capacity: Int?): Result<Unit> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase2SandboxStore.createSection(classId, name, capacity)
            return Result.success(Unit)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val resp = liveApi.createSection(bearer, body = SectionCreateDto(classId, name.trim().uppercase(), capacity))
            if (!resp.isSuccessful) error("Failed to create section.")
        }
    }

    suspend fun createSubject(session: UserSession, code: String, name: String, description: String): Result<Unit> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase2SandboxStore.createSubject(code, name, description)
            return Result.success(Unit)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val resp = liveApi.createSubject(bearer, body = SubjectCreateDto(code.trim().uppercase(), name.trim(), description.trim().ifBlank { null }))
            if (!resp.isSuccessful) error("Failed to create subject.")
        }
    }

    private suspend fun logAudit(
        api: SupabasePhase2Api,
        bearer: String,
        actorId: String,
        action: String,
        entityType: String,
        entityId: String?,
    ) {
        runCatching {
            api.insertAuditLog(bearer, AuditLogCreateDto(actorId, action, entityType, entityId))
        }
    }

    private fun StudentFullDto.toDomain(
        parentName: String,
        parentMobile: String,
        transferCertificate: TransferCertificateRecord?,
    ): StudentRecord {
        val resolvedStatus = if (transferCertificate != null) {
            StudentStatus.TRANSFERRED
        } else {
            StudentStatus.fromDb(status, isArchived)
        }
        return StudentRecord(
            id = id,
            admissionNumber = admissionNumber,
            fullName = fullName,
            dateOfBirth = dateOfBirth,
            gender = GenderOption.fromDb(gender),
            classId = classId,
            className = classInfo?.name.orEmpty(),
            sectionId = sectionId,
            sectionName = sectionInfo?.name.orEmpty(),
            academicYearId = academicYearId,
            academicYearName = academicYearInfo?.name.orEmpty(),
            admissionDate = admissionDate,
            photoUrl = photoUrl,
            parentName = parentName,
            parentMobile = parentMobile,
            address = address,
            emergencyContact = emergencyContact,
            previousSchool = previousSchool.orEmpty(),
            isArchived = isArchived || resolvedStatus != StudentStatus.ACTIVE,
            status = resolvedStatus,
            transferCertificate = transferCertificate,
        )
    }
}
