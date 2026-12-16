package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.Phase5FeeRepository
import com.example.domain.model.FeeManagementState
import com.example.domain.model.FeePaymentRecord
import com.example.domain.model.PaymentMethodOption
import com.example.domain.model.UserSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class FeeManagementViewModel(
    private val repository: Phase5FeeRepository = Phase5FeeRepository(),
) : ViewModel() {

    private val _state = MutableStateFlow(FeeManagementState())
    val state: StateFlow<FeeManagementState> = _state.asStateFlow()

    fun clearMessages() {
        _state.update { it.copy(feedbackMessage = null, errorMessage = null) }
    }

    fun loadFees(session: UserSession, scopedStudentIds: Set<String>? = null) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            repository.loadFeeState(session, scopedStudentIds)
                .onSuccess { loaded ->
                    _state.update {
                        loaded.copy(
                            isLoading = false,
                            feedbackMessage = it.feedbackMessage,
                        )
                    }
                }
                .onFailure { err ->
                    _state.update { it.copy(isLoading = false, errorMessage = err.message ?: "Unable to load fees.") }
                }
        }
    }

    fun createCategory(session: UserSession, name: String, description: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, errorMessage = null) }
            repository.createCategory(session, name, description)
                .onSuccess {
                    onSuccess()
                    _state.update { it.copy(isSubmitting = false, feedbackMessage = "Fee category added.") }
                    loadFees(session)
                }
                .onFailure { err ->
                    _state.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
        }
    }

    fun saveFeeStructure(
        session: UserSession,
        academicYearId: String,
        classId: String,
        categoryId: String,
        amountText: String,
        dueDate: String,
        onSuccess: () -> Unit,
    ) {
        val amount = amountText.trim().toDoubleOrNull()
        if (amount == null || amount < 0.0) {
            _state.update { it.copy(errorMessage = "Enter a valid non-negative INR amount.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, errorMessage = null) }
            repository.saveFeeStructure(session, academicYearId, classId, categoryId, amount, dueDate)
                .onSuccess {
                    onSuccess()
                    _state.update { it.copy(isSubmitting = false, feedbackMessage = "Class fee structure saved.") }
                    loadFees(session)
                }
                .onFailure { err ->
                    _state.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
        }
    }

    fun updateDiscount(
        session: UserSession,
        studentId: String,
        academicYearId: String,
        totalFeeInr: Double,
        discountText: String,
        sandboxAccountId: String,
        onSuccess: () -> Unit,
    ) {
        val discount = discountText.trim().toDoubleOrNull()
        if (discount == null || discount < 0.0) {
            _state.update { it.copy(errorMessage = "Enter a valid concession amount.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, errorMessage = null) }
            repository.upsertStudentAccount(session, studentId, academicYearId, totalFeeInr, discount, sandboxAccountId)
                .onSuccess {
                    onSuccess()
                    _state.update { it.copy(isSubmitting = false, feedbackMessage = "Student fee discount updated.") }
                    loadFees(session)
                }
                .onFailure { err ->
                    _state.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
        }
    }

    fun recordOfflinePayment(
        session: UserSession,
        accountId: String,
        studentId: String,
        amountText: String,
        method: PaymentMethodOption,
        notes: String,
        onSuccess: () -> Unit,
    ) {
        val amount = amountText.trim().toDoubleOrNull()
        if (amount == null || amount <= 0.0) {
            _state.update { it.copy(errorMessage = "Enter a valid payment amount greater than ₹0.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, errorMessage = null) }
            repository.recordOfflinePayment(session, accountId, studentId, amount, method, notes)
                .onSuccess { receipt ->
                    onSuccess()
                    _state.update { it.copy(isSubmitting = false, feedbackMessage = "Payment verified • Receipt $receipt") }
                    loadFees(session)
                }
                .onFailure { err ->
                    _state.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
        }
    }

    fun refundPayment(session: UserSession, paymentId: String, reason: String) {
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, errorMessage = null) }
            repository.refundPayment(session, paymentId, reason)
                .onSuccess {
                    _state.update { it.copy(isSubmitting = false, feedbackMessage = "Refund recorded and balance restored.") }
                    loadFees(session)
                }
                .onFailure { err ->
                    _state.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
        }
    }

    fun initiateParentOnlinePayment(
        session: UserSession,
        accountId: String,
        studentId: String,
        amountText: String,
        method: PaymentMethodOption,
        scopedStudentIds: Set<String>,
        onSuccess: () -> Unit,
    ) {
        val amount = amountText.trim().toDoubleOrNull()
        if (amount == null || amount <= 0.0) {
            _state.update { it.copy(errorMessage = "Enter a valid INR amount.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, errorMessage = null) }
            repository.initiateOnlinePayment(session, accountId, studentId, amount, method)
                .onSuccess { pending ->
                    onSuccess()
                    _state.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = "Order ${pending.gatewayOrderId} created (Pending server verification).",
                        )
                    }
                    loadFees(session, scopedStudentIds)
                }
                .onFailure { err ->
                    _state.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
        }
    }

    fun verifyOnlinePayment(
        session: UserSession,
        payment: FeePaymentRecord,
        gatewayPaymentId: String,
        gatewaySignature: String,
        scopedStudentIds: Set<String>?,
    ) {
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, errorMessage = null) }
            repository.verifyOnlinePaymentOnServer(session, payment, gatewayPaymentId, gatewaySignature)
                .onSuccess { receipt ->
                    _state.update {
                        it.copy(
                            isSubmitting = false,
                            feedbackMessage = "Server verification succeeded • Receipt $receipt",
                        )
                    }
                    loadFees(session, scopedStudentIds)
                }
                .onFailure { err ->
                    _state.update { it.copy(isSubmitting = false, errorMessage = err.message) }
                }
        }
    }
}
