package com.example.data.repository

import com.example.core.config.SupabaseConfig
import com.example.data.remote.FeeCategoryInsertDto
import com.example.data.remote.FeeStructureUpsertDto
import com.example.data.remote.GatewayTxInsertDto
import com.example.data.remote.OnlinePaymentInsertDto
import com.example.data.remote.RecordOfflinePaymentRpcRequest
import com.example.data.remote.RefundPaymentRpcRequest
import com.example.data.remote.StudentFeeAccountUpsertDto
import com.example.data.remote.SupabasePhase5And6Api
import com.example.data.remote.SupabasePhase5And6ClientFactory
import com.example.data.remote.VerifyGatewayRequestDto
import com.example.data.sandbox.Phase5And6SandboxStore
import com.example.domain.model.FeeCategoryItem
import com.example.domain.model.FeeManagementState
import com.example.domain.model.FeePaymentRecord
import com.example.domain.model.FeeStructureItem
import com.example.domain.model.PaymentMethodOption
import com.example.domain.model.PaymentModeOption
import com.example.domain.model.PaymentStatusOption
import com.example.domain.model.StudentFeeAccountItem
import com.example.domain.model.UserSession
import java.util.UUID

class Phase5FeeRepository(
    private val api: SupabasePhase5And6Api? = SupabasePhase5And6ClientFactory.create(),
) {

    private fun isLive(session: UserSession): Boolean =
        !session.isSandbox && SupabaseConfig.isConfigured && api != null

    suspend fun loadFeeState(
        session: UserSession,
        scopedStudentIds: Set<String>? = null,
    ): Result<FeeManagementState> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            val state = if (scopedStudentIds != null) {
                Phase5And6SandboxStore.feeSnapshotForStudents(scopedStudentIds)
            } else {
                Phase5And6SandboxStore.feeSnapshot()
            }
            return Result.success(state)
        }

        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val categories = liveApi.listFeeCategories(bearer).body().orEmpty().map {
                FeeCategoryItem(it.id, it.name, it.description.orEmpty())
            }
            val structures = liveApi.listFeeStructures(bearer).body().orEmpty().map {
                FeeStructureItem(
                    id = it.id,
                    academicYearId = it.academicYearId,
                    academicYearName = it.academicYearInfo?.name.orEmpty(),
                    classId = it.classId,
                    className = it.classInfo?.name.orEmpty(),
                    feeCategoryId = it.feeCategoryId,
                    categoryName = it.categoryInfo?.name.orEmpty(),
                    amountInr = it.amountInr,
                    dueDate = it.dueDate,
                )
            }
            val accounts = liveApi.listStudentFeeAccounts(bearer).body().orEmpty()
                .map {
                    StudentFeeAccountItem(
                        id = it.id,
                        studentId = it.studentId,
                        admissionNumber = it.studentInfo?.admissionNumber.orEmpty(),
                        studentName = it.studentInfo?.fullName.orEmpty(),
                        classId = it.studentInfo?.classId.orEmpty(),
                        className = it.studentInfo?.classInfo?.name.orEmpty(),
                        sectionName = it.studentInfo?.sectionInfo?.name.orEmpty(),
                        academicYearId = it.academicYearId,
                        academicYearName = it.academicYearInfo?.name.orEmpty(),
                        totalFeeInr = it.totalFeeInr,
                        discountInr = it.discountInr,
                        paidInr = it.paidInr,
                    )
                }
                .filter { scopedStudentIds == null || it.studentId in scopedStudentIds }

            val payments = liveApi.listPayments(bearer).body().orEmpty()
                .map {
                    val receipt = it.receipts?.firstOrNull()
                    val gw = it.gatewayTransactions?.firstOrNull()
                    FeePaymentRecord(
                        id = it.id,
                        studentFeeAccountId = it.studentFeeAccountId,
                        studentId = it.studentId,
                        studentName = it.studentInfo?.fullName.orEmpty(),
                        admissionNumber = it.studentInfo?.admissionNumber.orEmpty(),
                        className = it.studentInfo?.classInfo?.name.orEmpty(),
                        sectionName = it.studentInfo?.sectionInfo?.name.orEmpty(),
                        amountInr = it.amountInr,
                        paymentMethod = PaymentMethodOption.fromDb(it.paymentMethod),
                        paymentMode = PaymentModeOption.fromDb(it.paymentMode),
                        status = PaymentStatusOption.fromDb(it.status),
                        paidAtLabel = it.paidAt?.take(16)?.replace('T', ' ').orEmpty(),
                        notes = it.notes.orEmpty(),
                        receiptNumber = receipt?.receiptNumber,
                        gatewayOrderId = gw?.gatewayOrderId,
                        gatewayPaymentId = gw?.gatewayPaymentId,
                        signatureVerified = gw?.signatureVerified ?: (it.paymentMode == "offline" && it.status == "verified"),
                    )
                }
                .filter { scopedStudentIds == null || it.studentId in scopedStudentIds }

            FeeManagementState(
                categories = categories,
                structures = structures,
                accounts = accounts,
                payments = payments,
            )
        }
    }

    suspend fun createCategory(session: UserSession, name: String, description: String): Result<Unit> {
        if (name.isBlank()) return Result.failure(IllegalArgumentException("Fee category name is required."))
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase5And6SandboxStore.addFeeCategory(name, description)
            return Result.success(Unit)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val resp = liveApi.createFeeCategory(bearer, body = FeeCategoryInsertDto(name.trim(), description.trim().ifBlank { null }))
            if (!resp.isSuccessful) error("Unable to create fee category.")
        }
    }

    suspend fun saveFeeStructure(
        session: UserSession,
        academicYearId: String,
        classId: String,
        categoryId: String,
        amountInr: Double,
        dueDate: String?,
    ): Result<Unit> {
        if (amountInr < 0) return Result.failure(IllegalArgumentException("Amount cannot be negative."))
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            Phase5And6SandboxStore.upsertFeeStructure(academicYearId, classId, categoryId, amountInr, dueDate)
            return Result.success(Unit)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val resp = liveApi.upsertFeeStructure(
                bearer,
                body = FeeStructureUpsertDto(
                    academicYearId = academicYearId,
                    classId = classId,
                    feeCategoryId = categoryId,
                    amountInr = amountInr,
                    dueDate = dueDate?.takeIf { it.isNotBlank() },
                ),
            )
            if (!resp.isSuccessful) error("Failed to save class fee structure.")
        }
    }

    suspend fun upsertStudentAccount(
        session: UserSession,
        studentId: String,
        academicYearId: String,
        totalFeeInr: Double,
        discountInr: Double,
        sandboxAccountId: String? = null,
    ): Result<Unit> {
        if (totalFeeInr < 0 || discountInr < 0 || discountInr > totalFeeInr) {
            return Result.failure(IllegalArgumentException("Discount must be between ₹0 and total fee."))
        }
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            if (sandboxAccountId != null) {
                return Phase5And6SandboxStore.updateAccountDiscount(sandboxAccountId, discountInr)
            }
            return Result.success(Unit)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val resp = liveApi.upsertStudentFeeAccount(
                bearer,
                body = StudentFeeAccountUpsertDto(studentId, academicYearId, totalFeeInr, discountInr),
            )
            if (!resp.isSuccessful) error("Failed to update student fee account.")
        }
    }

    suspend fun recordOfflinePayment(
        session: UserSession,
        accountId: String,
        studentId: String,
        amountInr: Double,
        method: PaymentMethodOption,
        notes: String,
    ): Result<String> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            return Phase5And6SandboxStore.recordOfflinePayment(accountId, amountInr, method, notes)
                .map { it.receiptNumber ?: it.id }
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val resp = liveApi.recordOfflineFeePayment(
                bearer,
                body = RecordOfflinePaymentRpcRequest(
                    studentFeeAccountId = accountId,
                    studentId = studentId,
                    amountInr = amountInr,
                    paymentMethod = method.dbValue,
                    notes = notes.trim().ifBlank { null },
                ),
            )
            if (!resp.isSuccessful) error("Fee payment failed: ${resp.errorBody()?.string().orEmpty()}")
            resp.body()?.firstOrNull()?.receiptNumber ?: "Verified"
        }
    }

    suspend fun refundPayment(session: UserSession, paymentId: String, reason: String): Result<Unit> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            return Phase5And6SandboxStore.refundPayment(paymentId, reason)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val resp = liveApi.refundFeePayment(
                bearer,
                RefundPaymentRpcRequest(paymentId, reason.ifBlank { "Management refund" }),
            )
            if (!resp.isSuccessful) error("Refund failed.")
        }
    }

    /**
     * Initiates an online payment strictly as 'pending' with signatureVerified=false.
     * NEVER marks an online payment as successful on the client alone.
     */
    suspend fun initiateOnlinePayment(
        session: UserSession,
        accountId: String,
        studentId: String,
        amountInr: Double,
        method: PaymentMethodOption,
    ): Result<FeePaymentRecord> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            return Phase5And6SandboxStore.initiateOnlinePayment(accountId, amountInr, method)
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val created = liveApi.createPendingOnlinePayment(
                bearer,
                body = OnlinePaymentInsertDto(
                    studentFeeAccountId = accountId,
                    studentId = studentId,
                    amountInr = amountInr,
                    paymentMethod = method.dbValue,
                    paymentMode = "online",
                    status = "pending",
                    notes = "Online payment initiated; awaiting server signature verification",
                ),
            )
            val row = created.body()?.firstOrNull()
                ?: error("Unable to initiate pending payment order.")
            val orderId = "order_iemhs_${UUID.randomUUID().toString().take(8)}"
            liveApi.createGatewayOrderRecord(
                bearer,
                body = GatewayTxInsertDto(
                    paymentId = row.id,
                    provider = "gateway_server_verified",
                    gatewayOrderId = orderId,
                    signatureVerified = false,
                    rawStatus = "created",
                ),
            )
            FeePaymentRecord(
                id = row.id,
                studentFeeAccountId = row.studentFeeAccountId,
                studentId = row.studentId,
                studentName = row.studentInfo?.fullName.orEmpty(),
                admissionNumber = row.studentInfo?.admissionNumber.orEmpty(),
                className = row.studentInfo?.classInfo?.name.orEmpty(),
                sectionName = row.studentInfo?.sectionInfo?.name.orEmpty(),
                amountInr = row.amountInr,
                paymentMethod = PaymentMethodOption.fromDb(row.paymentMethod),
                paymentMode = PaymentModeOption.ONLINE,
                status = PaymentStatusOption.PENDING,
                paidAtLabel = row.paidAt?.take(16)?.replace('T', ' ').orEmpty(),
                notes = row.notes.orEmpty(),
                receiptNumber = null,
                gatewayOrderId = orderId,
                gatewayPaymentId = null,
                signatureVerified = false,
            )
        }
    }

    suspend fun verifyOnlinePaymentOnServer(
        session: UserSession,
        payment: FeePaymentRecord,
        gatewayPaymentId: String,
        gatewaySignature: String,
    ): Result<String> {
        val liveApi = api
        if (!isLive(session) || liveApi == null) {
            return Phase5And6SandboxStore.verifyOnlinePaymentSandboxServer(payment.id)
                .map { it.receiptNumber ?: it.id }
        }
        val orderId = payment.gatewayOrderId
            ?: return Result.failure(IllegalStateException("Missing gateway order ID."))
        if (gatewayPaymentId.isBlank() || gatewaySignature.isBlank()) {
            return Result.failure(IllegalArgumentException("Server verification requires gateway payment ID and HMAC signature."))
        }
        val bearer = "Bearer ${session.accessToken}"
        return runCatching {
            val resp = liveApi.verifyOnlineGatewayPayment(
                bearer,
                VerifyGatewayRequestDto(
                    paymentId = payment.id,
                    gatewayOrderId = orderId,
                    gatewayPaymentId = gatewayPaymentId.trim(),
                    gatewaySignature = gatewaySignature.trim(),
                ),
            )
            if (!resp.isSuccessful) {
                error("Server gateway verification rejected (${resp.code()}). Payment remains pending.")
            }
            val body = resp.body()
            if (body?.verified != true) {
                error(body?.error ?: "Gateway signature verification failed.")
            }
            body.receiptNumber ?: "Verified"
        }
    }
}
