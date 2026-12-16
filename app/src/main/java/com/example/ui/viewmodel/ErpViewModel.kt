package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SessionPreferences
import com.example.data.repository.AuthResult
import com.example.data.repository.ErpRepository
import com.example.domain.model.DashboardUiState
import com.example.domain.model.UserSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isSupabaseConfigured: Boolean = false,
)

class ErpViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ErpRepository(
        sessionPreferences = SessionPreferences(application.applicationContext)
    )

    private val _session = MutableStateFlow<UserSession?>(null)
    val session: StateFlow<UserSession?> = _session.asStateFlow()

    private val _isSessionInitialized = MutableStateFlow(false)
    val isSessionInitialized: StateFlow<Boolean> = _isSessionInitialized.asStateFlow()

    private val _loginState = MutableStateFlow(
        LoginUiState(isSupabaseConfigured = repository.isSupabaseConfigured)
    )
    val loginState: StateFlow<LoginUiState> = _loginState.asStateFlow()

    private val _dashboardState = MutableStateFlow<DashboardUiState>(DashboardUiState.Loading)
    val dashboardState: StateFlow<DashboardUiState> = _dashboardState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.sessionFlow.collectLatest { savedSession ->
                _session.value = savedSession
                _isSessionInitialized.value = true
                if (savedSession != null) {
                    refreshDashboard(savedSession)
                }
            }
        }
    }

    fun onEmailChanged(value: String) {
        _loginState.update { it.copy(email = value, errorMessage = null) }
    }

    fun onPasswordChanged(value: String) {
        _loginState.update { it.copy(password = value, errorMessage = null) }
    }

    fun fillCredentials(email: String, password: String) {
        _loginState.update { it.copy(email = email, password = password, errorMessage = null) }
    }

    fun signIn() {
        val current = _loginState.value
        viewModelScope.launch {
            _loginState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = repository.signIn(current.email, current.password)) {
                is AuthResult.Success -> {
                    _loginState.update {
                        it.copy(isLoading = false, password = "", errorMessage = null)
                    }
                }
                is AuthResult.Error -> {
                    _loginState.update {
                        it.copy(isLoading = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun refreshDashboard(activeSession: UserSession? = _session.value) {
        val target = activeSession ?: return
        viewModelScope.launch {
            _dashboardState.value = DashboardUiState.Loading
            _dashboardState.value = repository.loadDashboard(target)
        }
    }

    fun signOut() {
        val current = _session.value
        viewModelScope.launch {
            repository.signOut(current)
            _dashboardState.value = DashboardUiState.Loading
        }
    }
}
