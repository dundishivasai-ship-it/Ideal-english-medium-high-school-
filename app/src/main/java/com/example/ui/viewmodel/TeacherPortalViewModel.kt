package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.Phase3TeacherRepository
import com.example.domain.model.AttendanceRosterItem
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.ClassPerformanceSummary
import com.example.domain.model.ExamSubjectItem
import com.example.domain.model.HomeworkDraft
import com.example.domain.model.StudentMarkEntry
import com.example.domain.model.TeacherPortalState
import com.example.domain.model.TeacherScopedAssignment
import com.example.domain.model.UserSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TeacherPortalViewModel(
    private val repository: Phase3TeacherRepository = Phase3TeacherRepository(),
) : ViewModel() {

    private val _state = MutableStateFlow(
        TeacherPortalState(
            attendanceDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        )
    )
    val state: StateFlow<TeacherPortalState> = _state.asStateFlow()

    fun loadPortal(session: UserSession) {
        val currentDate = _state.value.attendanceDate
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            repository.loadInitialPortal(session, currentDate)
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
                            errorMessage = err.localizedMessage ?: "Failed to load Teacher Portal.",
                        )
                    }
                }
        }
    }

    fun clearMessages() {
        _state.update { it.copy(feedbackMessage = null, errorMessage = null) }
    }

    fun selectAttendanceSectionAndDate(session: UserSession, sectionId: String, date: String) {
        _state.update { it.copy(attendanceDate = date, isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            repository.loadAttendanceForSection(session, sectionId, date, _state.value.sectionStudents)
                .onSuccess { (roster, stats) ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            attendanceRoster = roster,
                            studentAttendanceStats = stats,
                        )
                    }
                }
                .onFailure { err ->
                    _state.update { it.copy(isLoading = false, errorMessage = err.localizedMessage) }
                }
        }
    }

    fun updateRosterStatus(studentId: String, status: AttendanceStatus) {
        _state.update { current ->
            current.copy(
                attendanceRoster = current.attendanceRoster.map { item ->
                    if (item.studentId == studentId) item.copy(status = status) else item
                }
            )
        }
    }

    fun updateRosterRemarks(studentId: String, remarks: String) {
        _state.update { current ->
            current.copy(
                attendanceRoster = current.attendanceRoster.map { item ->
                    if (item.studentId == studentId) item.copy(remarks = remarks) else item
                }
            )
        }
    }

    fun hasAttendanceCorrections(): Boolean =
        _state.value.attendanceRoster.any { it.savedStatus != null && it.savedStatus != it.status }

    fun saveAttendance(session: UserSession, assignment: TeacherScopedAssignment, correctionReason: String) {
        val current = _state.value
        if (current.attendanceDate.isBlank()) {
            _state.update { it.copy(errorMessage = "Enter a valid attendance date (YYYY-MM-DD).") }
            return
        }
        if (hasAttendanceCorrections() && correctionReason.isBlank()) {
            _state.update { it.copy(errorMessage = "Provide a correction reason when modifying saved attendance.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, errorMessage = null) }
            repository.saveAttendance(
                session = session,
                assignment = assignment,
                date = current.attendanceDate,
                entries = current.attendanceRoster,
                correctionReason = correctionReason,
            ).onSuccess {
                _state.update { it.copy(isSubmitting = false, feedbackMessage = "Attendance saved for ${current.attendanceDate}.") }
                selectAttendanceSectionAndDate(session, assignment.sectionId, current.attendanceDate)
            }.onFailure { err ->
                _state.update { it.copy(isSubmitting = false, errorMessage = err.localizedMessage) }
            }
        }
    }

    fun loadStudentHistory(session: UserSession, sectionId: String, studentId: String) {
        viewModelScope.launch {
            repository.loadStudentAttendanceHistory(session, sectionId, studentId)
                .onSuccess { history ->
                    _state.update { it.copy(selectedStudentHistory = history) }
                }
        }
    }

    fun saveHomework(session: UserSession, draft: HomeworkDraft, onDone: () -> Unit) {
        val assignment = _state.value.assignments.firstOrNull { it.id == draft.assignmentId }
        if (assignment == null || draft.title.isBlank() || draft.description.isBlank() || draft.dueDate.isBlank()) {
            _state.update { it.copy(errorMessage = "Class/subject, title, description, and due date are required.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, errorMessage = null) }
            repository.saveHomework(session, _state.value.teacherId, assignment, draft)
                .onSuccess {
                    onDone()
                    _state.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = if (draft.id == null) "Homework published." else "Homework updated.",
                        )
                    }
                    loadPortal(session)
                }
                .onFailure { err ->
                    _state.update { it.copy(isSubmitting = false, errorMessage = err.localizedMessage) }
                }
        }
    }

    fun deleteHomework(session: UserSession, homeworkId: String) {
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, errorMessage = null) }
            repository.deleteHomework(session, homeworkId)
                .onSuccess {
                    _state.update { it.copy(isSubmitting = false, feedbackMessage = "Homework deleted.") }
                    loadPortal(session)
                }
                .onFailure { err ->
                    _state.update { it.copy(isSubmitting = false, errorMessage = err.localizedMessage) }
                }
        }
    }

    fun selectExamSubject(session: UserSession, examSubject: ExamSubjectItem) {
        val allowedSections = _state.value.assignments.map { it.sectionId }.toSet()
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            repository.loadMarksForExamSubject(session, examSubject, _state.value.sectionStudents, allowedSections)
                .onSuccess { entries ->
                    _state.update { it.copy(isLoading = false, markEntries = entries) }
                }
                .onFailure { err ->
                    _state.update { it.copy(isLoading = false, errorMessage = err.localizedMessage) }
                }
        }
    }

    fun updateMarkEntry(studentId: String, marksText: String, isAbsent: Boolean, remarks: String) {
        _state.update { current ->
            current.copy(
                markEntries = current.markEntries.map { entry ->
                    if (entry.studentId == studentId) {
                        entry.copy(
                            obtainedMarksText = if (isAbsent) "" else marksText,
                            isAbsent = isAbsent,
                            remarks = remarks,
                        )
                    } else entry
                }
            )
        }
    }

    fun saveMarks(session: UserSession, examSubject: ExamSubjectItem) {
        val current = _state.value
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, errorMessage = null) }
            repository.saveMarks(session, examSubject, current.markEntries, current.gradeBands)
                .onSuccess {
                    _state.update { it.copy(isSubmitting = false, feedbackMessage = "Examination marks saved.") }
                    selectExamSubject(session, examSubject)
                }
                .onFailure { err ->
                    _state.update { it.copy(isSubmitting = false, errorMessage = err.localizedMessage) }
                }
        }
    }

    fun performanceSummary(examSubject: ExamSubjectItem, entries: List<StudentMarkEntry>): ClassPerformanceSummary =
        repository.computePerformanceSummary(examSubject, entries)
}
