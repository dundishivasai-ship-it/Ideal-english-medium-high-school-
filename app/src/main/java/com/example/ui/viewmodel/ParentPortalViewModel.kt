package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.Phase4ParentRepository
import com.example.domain.model.NotificationPreferencesItem
import com.example.domain.model.ParentChildProfile
import com.example.domain.model.ParentPortalState
import com.example.domain.model.UserSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ParentPortalViewModel(
    private val repository: Phase4ParentRepository = Phase4ParentRepository(),
) : ViewModel() {

    private val _state = MutableStateFlow(ParentPortalState())
    val state: StateFlow<ParentPortalState> = _state.asStateFlow()

    fun loadPortal(session: UserSession) {
        val currentChildId = _state.value.selectedChildId.takeIf { it.isNotBlank() }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            repository.loadPortal(session, currentChildId)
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
                            errorMessage = err.localizedMessage ?: "Failed to load Parent Portal.",
                        )
                    }
                }
        }
    }

    fun selectChild(session: UserSession, child: ParentChildProfile) {
        _state.update { it.copy(selectedChildId = child.studentId, isLoading = true) }
        viewModelScope.launch {
            repository.loadChildData(session, child)
                .onSuccess { bundle ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            attendanceSummary = bundle.attendance,
                            homeworkList = bundle.homework,
                            examResults = bundle.results,
                            timetableSlots = bundle.timetable,
                        )
                    }
                }
                .onFailure { err ->
                    _state.update { it.copy(isLoading = false, errorMessage = err.localizedMessage) }
                }
        }
    }

    fun markNotificationRead(session: UserSession, notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(session, notificationId)
                .onSuccess {
                    _state.update { current ->
                        current.copy(
                            notifications = current.notifications.map { n ->
                                if (n.id == notificationId) n.copy(isRead = true) else n
                            }
                        )
                    }
                }
        }
    }

    fun savePreferences(session: UserSession, prefs: NotificationPreferencesItem) {
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, errorMessage = null) }
            repository.savePreferences(session, prefs)
                .onSuccess { saved ->
                    _state.update {
                        it.copy(
                            isSubmitting = false,
                            preferences = saved,
                            feedbackMessage = "Notification preferences updated.",
                        )
                    }
                }
                .onFailure { err ->
                    _state.update { it.copy(isSubmitting = false, errorMessage = err.localizedMessage) }
                }
        }
    }

    fun clearMessages() {
        _state.update { it.copy(feedbackMessage = null, errorMessage = null) }
    }
}
