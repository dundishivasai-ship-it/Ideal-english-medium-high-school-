package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.export.ErpReportExporter
import com.example.data.repository.Phase6AdminRepository
import com.example.domain.model.AdminReportsState
import com.example.domain.model.ErpReportType
import com.example.domain.model.FeeManagementState
import com.example.domain.model.ManagementDirectoryState
import com.example.domain.model.NewUserAccountDraft
import com.example.domain.model.SchoolSettingsConfig
import com.example.domain.model.UserRole
import com.example.domain.model.UserSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AdminReportsViewModel(
    private val repository: Phase6AdminRepository = Phase6AdminRepository(),
) : ViewModel() {

    private val _state = MutableStateFlow(AdminReportsState())
    val state: StateFlow<AdminReportsState> = _state.asStateFlow()

    fun clearMessages() {
        _state.update { it.copy(feedbackMessage = null, errorMessage = null) }
    }

    fun loadAdminData(session: UserSession) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            repository.loadAdminState(session)
                .onSuccess { loaded ->
                    _state.update {
                        loaded.copy(
                            isLoading = false,
                            activeReport = it.activeReport,
                            feedbackMessage = it.feedbackMessage,
                        )
                    }
                }
                .onFailure { err ->
                    _state.update { it.copy(isLoading = false, errorMessage = err.message ?: "Unable to load admin settings.") }
                }
        }
    }

    fun generateReport(
        reportType: ErpReportType,
        feeState: FeeManagementState,
        directory: ManagementDirectoryState,
    ) {
        val preview = ErpReportExporter.buildReport(reportType, feeState, directory)
        _state.update { it.copy(activeReport = preview) }
    }

    fun saveSchoolSettings(
        session: UserSession,
        config: SchoolSettingsConfig,
        onPrincipalNameSynced: (String) -> Unit = {},
    ) {
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, errorMessage = null) }
            repository.saveSchoolSettings(session, config)
                .onSuccess {
                    onPrincipalNameSynced(config.principalName.trim())
                    _state.update { it.copy(isSubmitting = false, feedbackMessage = "School settings & Principal name saved.") }
                    loadAdminData(session)
                }
                .onFailure { err ->
                    _state.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
        }
    }

    fun updatePrincipalName(
        session: UserSession,
        newPrincipalName: String,
        onUpdated: (String) -> Unit = {},
    ) {
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, errorMessage = null) }
            repository.updatePrincipalName(session, _state.value.schoolSettings?.id, newPrincipalName)
                .onSuccess { cleanName ->
                    onUpdated(cleanName)
                    _state.update {
                        it.copy(
                            isSubmitting = false,
                            schoolSettings = it.schoolSettings?.copy(principalName = cleanName),
                            feedbackMessage = "Principal name updated to $cleanName.",
                        )
                    }
                    loadAdminData(session)
                }
                .onFailure { err ->
                    _state.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
        }
    }

    fun publishAnnouncement(
        session: UserSession,
        title: String,
        body: String,
        targetRole: String,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, errorMessage = null) }
            repository.publishAnnouncement(session, title, body, targetRole)
                .onSuccess {
                    onSuccess()
                    _state.update { it.copy(isSubmitting = false, feedbackMessage = "Announcement published.") }
                    loadAdminData(session)
                }
                .onFailure { err ->
                    _state.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
        }
    }

    fun updateUserRole(session: UserSession, roleId: String, newRole: UserRole) {
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, errorMessage = null) }
            repository.updateUserRole(session, roleId, newRole)
                .onSuccess {
                    _state.update { it.copy(isSubmitting = false, feedbackMessage = "Role permission updated.") }
                    loadAdminData(session)
                }
                .onFailure { err ->
                    _state.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
        }
    }

    fun setAccountActive(session: UserSession, roleId: String, userId: String, active: Boolean) {
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, errorMessage = null) }
            repository.setAccountActive(session, roleId, userId, active)
                .onSuccess {
                    _state.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = if (active) "Account authorized." else "Account suspended.",
                        )
                    }
                    loadAdminData(session)
                }
                .onFailure { err ->
                    _state.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
        }
    }

    fun createAuthorizedAccount(
        session: UserSession,
        draft: NewUserAccountDraft,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, errorMessage = null) }
            repository.createAuthorizedAccount(session, draft)
                .onSuccess { created ->
                    onSuccess()
                    _state.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = "Authorized ${created.role.displayLabel} account created for ${created.fullName}.",
                        )
                    }
                    loadAdminData(session)
                }
                .onFailure { err ->
                    _state.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
        }
    }

    fun addTimetableSlot(
        session: UserSession,
        academicYearId: String,
        classId: String,
        className: String,
        sectionId: String,
        sectionName: String,
        subjectId: String,
        subjectName: String,
        teacherId: String,
        teacherName: String,
        dayOfWeek: Int,
        periodText: String,
        startTime: String,
        endTime: String,
        onSuccess: () -> Unit,
    ) {
        val period = periodText.trim().toIntOrNull()
        if (period == null || period <= 0) {
            _state.update { it.copy(errorMessage = "Enter a valid positive period number.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, errorMessage = null) }
            repository.addTimetableSlot(
                session, academicYearId, classId, className, sectionId, sectionName,
                subjectId, subjectName, teacherId, teacherName, dayOfWeek, period, startTime, endTime
            )
                .onSuccess {
                    onSuccess()
                    _state.update { it.copy(isSubmitting = false, feedbackMessage = "Timetable slot scheduled.") }
                    loadAdminData(session)
                }
                .onFailure { err ->
                    _state.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
        }
    }

    fun deleteTimetableSlot(session: UserSession, slotId: String) {
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, errorMessage = null) }
            repository.deleteTimetableSlot(session, slotId)
                .onSuccess {
                    _state.update { it.copy(isSubmitting = false, feedbackMessage = "Timetable slot deleted.") }
                    loadAdminData(session)
                }
                .onFailure { err ->
                    _state.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
        }
    }

    fun postMessage(message: String) {
        _state.update { it.copy(feedbackMessage = message) }
    }
}
