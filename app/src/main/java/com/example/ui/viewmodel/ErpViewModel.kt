package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.security.PhoneNumberNormalizer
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
    val countryCode: String = PhoneNumberNormalizer.DEFAULT_COUNTRY_CODE,
    val mobileDigits: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val isSupabaseConfigured: Boolean = false,
)

data class ForgotPasswordUiState(
    val isVisible: Boolean = false,
    val step: Int = 1, // 1 = enter registered mobile, 2 = verify code & set new password
    val mobileDigits: String = "",
    val verificationCode: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val isLoading: Boolean = false,
    val statusMessage: String? = null,
    val sandboxPreviewCode: String? = null,
    val errorMessage: String? = null,
)

data class ChangePasswordUiState(
    val isVisible: Boolean = false,
    val currentPassword: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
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

    private val _forgotPasswordState = MutableStateFlow(ForgotPasswordUiState())
    val forgotPasswordState: StateFlow<ForgotPasswordUiState> = _forgotPasswordState.asStateFlow()

    private val _changePasswordState = MutableStateFlow(ChangePasswordUiState())
    val changePasswordState: StateFlow<ChangePasswordUiState> = _changePasswordState.asStateFlow()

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

    fun onMobileChanged(value: String) {
        val sanitized = PhoneNumberNormalizer.sanitizeLocalDigits(value)
        _loginState.update { it.copy(mobileDigits = sanitized, errorMessage = null, infoMessage = null) }
    }

    fun onPasswordChanged(value: String) {
        _loginState.update { it.copy(password = value, errorMessage = null, infoMessage = null) }
    }

    fun fillCredentials(mobileNumber: String, password: String) {
        val localDigits = PhoneNumberNormalizer.sanitizeLocalDigits(mobileNumber)
        _loginState.update {
            it.copy(
                mobileDigits = localDigits,
                password = password,
                errorMessage = null,
                infoMessage = null,
            )
        }
    }

    fun signIn() {
        val current = _loginState.value
        val fullMobile = "${current.countryCode}${current.mobileDigits}"
        viewModelScope.launch {
            _loginState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            when (val result = repository.signIn(fullMobile, current.password)) {
                is AuthResult.Success -> {
                    _loginState.update {
                        it.copy(isLoading = false, password = "", errorMessage = null, infoMessage = null)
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

    // ---- Forgot Password Flow ----

    fun openForgotPassword() {
        _forgotPasswordState.value = ForgotPasswordUiState(
            isVisible = true,
            step = 1,
            mobileDigits = _loginState.value.mobileDigits,
        )
    }

    fun dismissForgotPassword() {
        _forgotPasswordState.value = ForgotPasswordUiState(isVisible = false)
    }

    fun onForgotMobileChanged(value: String) {
        val sanitized = PhoneNumberNormalizer.sanitizeLocalDigits(value)
        _forgotPasswordState.update { it.copy(mobileDigits = sanitized, errorMessage = null) }
    }

    fun onForgotCodeChanged(value: String) {
        val digits = value.filter { it.isDigit() }.take(6)
        _forgotPasswordState.update { it.copy(verificationCode = digits, errorMessage = null) }
    }

    fun onForgotNewPasswordChanged(value: String) {
        _forgotPasswordState.update { it.copy(newPassword = value, errorMessage = null) }
    }

    fun onForgotConfirmPasswordChanged(value: String) {
        _forgotPasswordState.update { it.copy(confirmPassword = value, errorMessage = null) }
    }

    fun submitForgotPasswordStep1() {
        val current = _forgotPasswordState.value
        val fullMobile = "${PhoneNumberNormalizer.DEFAULT_COUNTRY_CODE}${current.mobileDigits}"
        viewModelScope.launch {
            _forgotPasswordState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.initiatePasswordRecovery(fullMobile)
                .onSuccess { res ->
                    _forgotPasswordState.update {
                        it.copy(
                            isLoading = false,
                            step = 2,
                            statusMessage = res.message,
                            sandboxPreviewCode = res.sandboxPreviewCode,
                            errorMessage = null,
                        )
                    }
                }
                .onFailure { err ->
                    _forgotPasswordState.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Unable to start password recovery.")
                    }
                }
        }
    }

    fun submitForgotPasswordStep2() {
        val current = _forgotPasswordState.value
        if (current.newPassword != current.confirmPassword) {
            _forgotPasswordState.update { it.copy(errorMessage = "New password and confirmation do not match.") }
            return
        }
        val fullMobile = "${PhoneNumberNormalizer.DEFAULT_COUNTRY_CODE}${current.mobileDigits}"
        viewModelScope.launch {
            _forgotPasswordState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.completePasswordRecovery(
                rawMobile = fullMobile,
                verificationCode = current.verificationCode,
                newPassword = current.newPassword,
            )
                .onSuccess {
                    _forgotPasswordState.value = ForgotPasswordUiState(isVisible = false)
                    _loginState.update {
                        it.copy(
                            mobileDigits = current.mobileDigits,
                            password = "",
                            errorMessage = null,
                            infoMessage = "Password reset successfully. Sign in using your registered mobile number and new password.",
                        )
                    }
                }
                .onFailure { err ->
                    _forgotPasswordState.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Unable to reset password.")
                    }
                }
        }
    }

    // ---- Change Password Flow ----

    fun openChangePassword() {
        _changePasswordState.value = ChangePasswordUiState(isVisible = true)
    }

    fun dismissChangePassword() {
        _changePasswordState.value = ChangePasswordUiState(isVisible = false)
    }

    fun onChangeCurrentPassword(value: String) {
        _changePasswordState.update { it.copy(currentPassword = value, errorMessage = null) }
    }

    fun onChangeNewPassword(value: String) {
        _changePasswordState.update { it.copy(newPassword = value, errorMessage = null) }
    }

    fun onChangeConfirmPassword(value: String) {
        _changePasswordState.update { it.copy(confirmPassword = value, errorMessage = null) }
    }

    fun submitChangePassword(onChanged: (String) -> Unit = {}) {
        val active = _session.value ?: return
        val current = _changePasswordState.value
        if (current.currentPassword.isBlank() || current.newPassword.isBlank()) {
            _changePasswordState.update { it.copy(errorMessage = "Enter current and new passwords.") }
            return
        }
        if (current.newPassword != current.confirmPassword) {
            _changePasswordState.update { it.copy(errorMessage = "New password and confirmation do not match.") }
            return
        }

        viewModelScope.launch {
            _changePasswordState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.changePassword(active, current.currentPassword, current.newPassword)
                .onSuccess {
                    _changePasswordState.value = ChangePasswordUiState(isVisible = false)
                    onChanged("Password updated securely.")
                }
                .onFailure { err ->
                    _changePasswordState.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Unable to change password.")
                    }
                }
        }
    }

    fun syncPrincipalDisplayName(newPrincipalName: String) {
        val active = _session.value ?: return
        if (active.role == com.example.domain.model.UserRole.MANAGEMENT) {
            viewModelScope.launch {
                repository.syncLocalSessionDisplayName(newPrincipalName)
                refreshDashboard(active.copy(fullName = newPrincipalName.trim()))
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
