package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.Phase2ManagementRepository
import com.example.domain.model.ManagementDirectoryState
import com.example.domain.model.ParentDraft
import com.example.domain.model.ParentRelationship
import com.example.domain.model.StudentDraft
import com.example.domain.model.StudentRecord
import com.example.domain.model.TeacherDraft
import com.example.domain.model.TransferCertificateDraft
import com.example.domain.model.TransferCertificateRecord
import com.example.domain.model.UserSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ManagementDirectoryViewModel(
    private val repository: Phase2ManagementRepository = Phase2ManagementRepository(),
) : ViewModel() {

    private val _state = MutableStateFlow(ManagementDirectoryState())
    val state: StateFlow<ManagementDirectoryState> = _state.asStateFlow()

    fun loadDirectory(session: UserSession) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            repository.loadDirectory(session)
                .onSuccess { loaded ->
                    _state.update {
                        loaded.copy(
                            isLoading = false,
                            isSubmitting = false,
                            feedbackMessage = it.feedbackMessage,
                        )
                    }
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.localizedMessage ?: "Failed to load directory data.",
                        )
                    }
                }
        }
    }

    fun nextAdmissionNumber(): String =
        repository.generateUniqueAdmissionNumber(_state.value.students)

    fun nextTcNumber(): String =
        repository.generateNextTcNumber(_state.value.transferCertificates)

    fun clearMessages() {
        _state.update { it.copy(feedbackMessage = null, errorMessage = null) }
    }

    fun saveStudent(session: UserSession, draft: StudentDraft, onDone: () -> Unit) {
        if (draft.admissionNumber.isBlank() || draft.fullName.isBlank() ||
            draft.dateOfBirth.isBlank() || draft.classId.isBlank() ||
            draft.sectionId.isBlank() || draft.academicYearId.isBlank() ||
            draft.admissionDate.isBlank() || draft.address.isBlank() ||
            draft.emergencyContact.isBlank()
        ) {
            _state.update { it.copy(errorMessage = "Please fill all required student admission fields.") }
            return
        }
        runAction(
            session = session,
            successMessage = if (draft.id == null) "Student admitted successfully." else "Student record updated.",
            action = { repository.saveStudent(session, draft) },
            onSuccess = onDone,
        )
    }

    fun setStudentArchived(session: UserSession, studentId: String, archived: Boolean) {
        runAction(
            session = session,
            successMessage = if (archived) "Student archived." else "Student restored.",
            action = { repository.setStudentArchived(session, studentId, archived) },
        )
    }

    fun promoteStudents(
        session: UserSession,
        students: List<StudentRecord>,
        targetAcademicYearId: String,
        targetClassId: String,
        targetSectionId: String,
        onDone: () -> Unit,
    ) {
        if (students.isEmpty() || targetAcademicYearId.isBlank() || targetClassId.isBlank() || targetSectionId.isBlank()) {
            _state.update { it.copy(errorMessage = "Select students, target academic year, class, and section.") }
            return
        }
        runAction(
            session = session,
            successMessage = "${students.size} student(s) promoted while preserving prior academic records.",
            action = {
                repository.promoteStudents(
                    session,
                    students,
                    targetAcademicYearId,
                    targetClassId,
                    targetSectionId,
                )
            },
            onSuccess = onDone,
        )
    }

    fun loadStudentHistory(session: UserSession, studentId: String) {
        viewModelScope.launch {
            repository.loadStudentHistory(session, studentId)
                .onSuccess { history ->
                    _state.update { it.copy(selectedStudentHistory = history) }
                }
        }
    }

    fun loadStudentSnapshot(session: UserSession, student: StudentRecord) {
        viewModelScope.launch {
            repository.loadStudentHistoricalSnapshot(session, student)
                .onSuccess { snap ->
                    _state.update {
                        it.copy(
                            selectedStudentHistory = snap.academicHistory,
                            selectedStudentSnapshot = snap,
                        )
                    }
                }
        }
    }

    fun issueTransferCertificate(
        session: UserSession,
        draft: TransferCertificateDraft,
        student: StudentRecord,
        principalName: String,
        onIssued: (TransferCertificateRecord) -> Unit,
    ) {
        if (draft.tcNumber.isBlank() || draft.issueDate.isBlank() || draft.leavingDate.isBlank() || draft.reasonForLeaving.isBlank()) {
            _state.update {
                it.copy(errorMessage = "Enter TC Number, issue date, leaving date, and reason for leaving.")
            }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, errorMessage = null) }
            repository.issueTransferCertificate(session, draft, student, principalName)
                .onSuccess { record ->
                    _state.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = "TC ${record.tcNumber} issued. ${student.fullName} marked as Transferred (all historical records preserved).",
                        )
                    }
                    onIssued(record)
                    loadDirectory(session)
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = err.localizedMessage ?: "Unable to issue Transfer Certificate.",
                        )
                    }
                }
        }
    }

    fun saveTeacher(session: UserSession, draft: TeacherDraft, onDone: () -> Unit) {
        if (draft.teacherCode.isBlank() || draft.fullName.isBlank() ||
            draft.contactNumber.isBlank() || draft.email.isBlank() || draft.joiningDate.isBlank()
        ) {
            _state.update { it.copy(errorMessage = "Please enter Teacher ID, name, contact, email, and joining date.") }
            return
        }
        runAction(
            session = session,
            successMessage = if (draft.id == null) "Teacher profile saved." else "Teacher profile updated.",
            action = { repository.saveTeacher(session, draft) },
            onSuccess = onDone,
        )
    }

    fun assignTeacher(
        session: UserSession,
        teacherId: String,
        academicYearId: String,
        classId: String,
        sectionId: String,
        subjectId: String,
        isClassTeacher: Boolean,
        onDone: () -> Unit,
    ) {
        if (academicYearId.isBlank() || classId.isBlank() || sectionId.isBlank() || subjectId.isBlank()) {
            _state.update { it.copy(errorMessage = "Select academic year, class, section, and subject.") }
            return
        }
        runAction(
            session = session,
            successMessage = "Teacher assigned to class and subject.",
            action = {
                repository.assignTeacher(
                    session,
                    teacherId,
                    academicYearId,
                    classId,
                    sectionId,
                    subjectId,
                    isClassTeacher,
                )
            },
            onSuccess = onDone,
        )
    }

    fun removeTeacherAssignment(session: UserSession, assignmentId: String) {
        runAction(
            session = session,
            successMessage = "Assignment removed.",
            action = { repository.removeTeacherAssignment(session, assignmentId) },
        )
    }

    fun saveParent(session: UserSession, draft: ParentDraft, onDone: () -> Unit) {
        if (draft.fullName.isBlank() || draft.mobileNumber.isBlank()) {
            _state.update { it.copy(errorMessage = "Parent full name and mobile number are required.") }
            return
        }
        runAction(
            session = session,
            successMessage = if (draft.id == null) "Parent profile saved." else "Parent profile updated.",
            action = { repository.saveParent(session, draft) },
            onSuccess = onDone,
        )
    }

    fun linkParentStudent(
        session: UserSession,
        parentId: String,
        studentId: String,
        relationship: ParentRelationship,
        isPrimary: Boolean,
        onDone: () -> Unit,
    ) {
        if (studentId.isBlank()) {
            _state.update { it.copy(errorMessage = "Select a student to link.") }
            return
        }
        runAction(
            session = session,
            successMessage = "Student linked to parent account.",
            action = { repository.linkParentToStudent(session, parentId, studentId, relationship, isPrimary) },
            onSuccess = onDone,
        )
    }

    fun unlinkParentStudent(session: UserSession, linkId: String) {
        runAction(
            session = session,
            successMessage = "Student link removed.",
            action = { repository.unlinkParentFromStudent(session, linkId) },
        )
    }

    fun createAcademicYear(
        session: UserSession,
        name: String,
        startDate: String,
        endDate: String,
        activateNow: Boolean,
        onDone: () -> Unit,
    ) {
        if (name.isBlank() || startDate.isBlank() || endDate.isBlank()) {
            _state.update { it.copy(errorMessage = "Academic year name, start date, and end date are required.") }
            return
        }
        runAction(
            session = session,
            successMessage = "Academic year saved.",
            action = { repository.createAcademicYear(session, name, startDate, endDate, activateNow) },
            onSuccess = onDone,
        )
    }

    fun activateAcademicYear(session: UserSession, academicYearId: String) {
        runAction(
            session = session,
            successMessage = "Active academic year updated.",
            action = { repository.activateAcademicYear(session, academicYearId) },
        )
    }

    fun createClass(session: UserSession, name: String, displayOrderText: String, onDone: () -> Unit) {
        val order = displayOrderText.toIntOrNull()
        if (name.isBlank() || order == null || order < 0) {
            _state.update { it.copy(errorMessage = "Enter a valid class name and numeric display order.") }
            return
        }
        runAction(
            session = session,
            successMessage = "Class added.",
            action = { repository.createClass(session, name, order) },
            onSuccess = onDone,
        )
    }

    fun createSection(session: UserSession, classId: String, name: String, capacityText: String, onDone: () -> Unit) {
        if (classId.isBlank() || name.isBlank()) {
            _state.update { it.copy(errorMessage = "Select a class and enter section name.") }
            return
        }
        val cap = capacityText.trim().takeIf { it.isNotBlank() }?.toIntOrNull()
        runAction(
            session = session,
            successMessage = "Section added.",
            action = { repository.createSection(session, classId, name, cap) },
            onSuccess = onDone,
        )
    }

    fun createSubject(session: UserSession, code: String, name: String, description: String, onDone: () -> Unit) {
        if (code.isBlank() || name.isBlank()) {
            _state.update { it.copy(errorMessage = "Subject code and name are required.") }
            return
        }
        runAction(
            session = session,
            successMessage = "Subject added.",
            action = { repository.createSubject(session, code, name, description) },
            onSuccess = onDone,
        )
    }

    private fun runAction(
        session: UserSession,
        successMessage: String,
        action: suspend () -> Result<Unit>,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, errorMessage = null) }
            action()
                .onSuccess {
                    onSuccess()
                    _state.update { it.copy(isSubmitting = false, feedbackMessage = successMessage) }
                    loadDirectory(session)
                }
                .onFailure { err ->
                    _state.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = err.localizedMessage ?: "Operation failed.",
                        )
                    }
                }
        }
    }
}
