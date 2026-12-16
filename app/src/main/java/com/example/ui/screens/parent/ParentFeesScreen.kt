package com.example.ui.screens.parent

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.pdf.FeeReceiptPdfGenerator
import com.example.domain.model.FeeManagementState
import com.example.domain.model.FeePaymentRecord
import com.example.domain.model.ParentPortalState
import com.example.domain.model.PaymentMethodOption
import com.example.domain.model.PaymentStatusOption
import com.example.domain.model.StudentFeeAccountItem
import com.example.domain.model.UserSession
import com.example.ui.components.ErpDropdownSelector
import com.example.ui.components.StatMetricCard
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.FeeManagementViewModel
import com.example.ui.viewmodel.ParentPortalViewModel
import java.util.Locale

@Composable
fun ParentFeesScreen(
    session: UserSession,
    portalState: ParentPortalState,
    feeState: FeeManagementState,
    parentViewModel: ParentPortalViewModel,
    feeViewModel: FeeManagementViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val child = portalState.selectedChild
    val scopedIds = remember(portalState.children) { portalState.children.map { it.studentId }.toSet() }
    var payDialogAccount by remember { mutableStateOf<StudentFeeAccountItem?>(null) }
    var verifyTarget by remember { mutableStateOf<FeePaymentRecord?>(null) }
    var pendingPdfPayment by remember { mutableStateOf<FeePaymentRecord?>(null) }

    val saveReceiptPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val payment = pendingPdfPayment
        if (uri != null && payment != null) {
            val acct = feeState.accounts.firstOrNull { it.id == payment.studentFeeAccountId }
            FeeReceiptPdfGenerator.writeReceiptPdfToUri(context, uri, payment, acct)
        }
        pendingPdfPayment = null
    }

    payDialogAccount?.let { acct ->
        InitiateOnlinePayDialog(
            account = acct,
            isSubmitting = feeState.isSubmitting,
            onInitiate = { amountText, method ->
                feeViewModel.initiateParentOnlinePayment(
                    session = session,
                    accountId = acct.id,
                    studentId = acct.studentId,
                    amountText = amountText,
                    method = method,
                    scopedStudentIds = scopedIds,
                ) { payDialogAccount = null }
            },
            onDismiss = { payDialogAccount = null },
        )
    }

    verifyTarget?.let { pay ->
        VerifyOnlineOrderDialog(
            session = session,
            payment = pay,
            isSubmitting = feeState.isSubmitting,
            onVerify = { gwPayId, gwSig ->
                feeViewModel.verifyOnlinePayment(session, pay, gwPayId, gwSig, scopedIds)
                verifyTarget = null
            },
            onDismiss = { verifyTarget = null },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Fees & Printable Receipts (₹)", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
            ParentChildSelectorRow(session, portalState.children, portalState.selectedChildId, parentViewModel)
        }

        if (child == null) {
            item { ParentEmptyCard("No linked student selected.") }
            return@LazyColumn
        }

        val childAccount = feeState.accounts.firstOrNull { it.studentId == child.studentId }
        val childStructures = feeState.structures.filter { it.classId == child.classId }
        val childPayments = feeState.payments.filter { it.studentId == child.studentId }

        if (childAccount != null) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatMetricCard(
                        title = "Pending Balance",
                        value = "₹%,.0f".format(Locale.US, childAccount.pendingInr),
                        subtitle = "Net Fee ₹%,.0f".format(Locale.US, childAccount.netPayableInr),
                        icon = Icons.Filled.AccountBalanceWallet,
                        accentColor = if (childAccount.pendingInr > 0) AmberWarning else EmeraldSuccess,
                        modifier = Modifier.weight(1f),
                    )
                    StatMetricCard(
                        title = "Total Paid",
                        value = "₹%,.0f".format(Locale.US, childAccount.paidInr),
                        subtitle = "Concession ₹%,.0f".format(Locale.US, childAccount.discountInr),
                        icon = Icons.Filled.VerifiedUser,
                        accentColor = EmeraldSuccess,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (childAccount.pendingInr > 0) {
                item {
                    Button(
                        onClick = { payDialogAccount = childAccount },
                        modifier = Modifier.fillMaxWidth().testTag("parent_pay_online_button"),
                    ) {
                        Icon(Icons.Filled.Payment, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pay Fee Online (UPI / Card / Net Banking)")
                    }
                }
            }
        } else {
            item {
                ParentEmptyCard("No fee account assigned for ${child.fullName} yet.")
            }
        }

        if (childStructures.isNotEmpty()) {
            item { Text("Class ${child.className} Fee Structure", style = MaterialTheme.typography.titleMedium) }
            items(childStructures, key = { it.id }) { fs ->
                Card(
                    shape = MaterialTheme.shapes.small,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(fs.categoryName, style = MaterialTheme.typography.titleSmall)
                            Text("Due: ${fs.dueDate ?: "As per schedule"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("₹%,.0f".format(Locale.US, fs.amountInr), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item { Text("Payment History & A4 Receipts", style = MaterialTheme.typography.titleMedium) }

        if (childPayments.isEmpty()) {
            item { ParentEmptyCard("No fee payments recorded for ${child.fullName} yet.") }
        } else {
            items(childPayments, key = { it.id }) { pay ->
                val (bg, fg) = when (pay.status) {
                    PaymentStatusOption.VERIFIED -> EmeraldContainer to EmeraldSuccess
                    PaymentStatusOption.PENDING -> AmberContainer to AmberWarning
                    PaymentStatusOption.FAILED, PaymentStatusOption.REFUNDED -> CrimsonContainer to CrimsonError
                }
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("₹%,.0f • ${pay.paymentMethod.label}".format(Locale.US, pay.amountInr), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "${pay.receiptNumber ?: pay.gatewayOrderId ?: "Order"} • ${pay.paidAtLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(color = bg, shape = MaterialTheme.shapes.extraSmall) {
                                Text(pay.status.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = fg, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                        if (pay.status == PaymentStatusOption.VERIFIED) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { FeeReceiptPdfGenerator.printFeeReceipt(context, pay, childAccount) },
                                    modifier = Modifier.weight(1f).testTag("parent_print_receipt_button"),
                                ) {
                                    Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Print A4 Receipt")
                                }
                                Button(
                                    onClick = {
                                        pendingPdfPayment = pay
                                        saveReceiptPdfLauncher.launch("${pay.receiptNumber ?: "Receipt"}.pdf")
                                    },
                                    modifier = Modifier.weight(1f).testTag("parent_download_receipt_button"),
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Download PDF")
                                }
                            }
                        } else if (pay.status == PaymentStatusOption.PENDING) {
                            Surface(color = AmberContainer, shape = MaterialTheme.shapes.small) {
                                Text(
                                    "Online payments are NEVER marked paid by client response alone. Verify via server gateway signature.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberWarning,
                                    modifier = Modifier.padding(8.dp),
                                )
                            }
                            OutlinedButton(
                                onClick = { verifyTarget = pay },
                                modifier = Modifier.fillMaxWidth().testTag("verify_online_order_button"),
                            ) {
                                Text(if (session.isSandbox) "Run Sandbox Server Verification" else "Verify Gateway Signature on Server")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InitiateOnlinePayDialog(
    account: StudentFeeAccountItem,
    isSubmitting: Boolean,
    onInitiate: (amountText: String, method: PaymentMethodOption) -> Unit,
    onDismiss: () -> Unit,
) {
    var amountText by remember { mutableStateOf(account.pendingInr.toInt().toString()) }
    val onlineMethods = listOf(PaymentMethodOption.UPI, PaymentMethodOption.CARD, PaymentMethodOption.NET_BANKING)
    var method by remember { mutableStateOf(PaymentMethodOption.UPI) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Initiate Online Payment") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Order will be created as Pending until verified by the server payment gateway Edge Function.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Installment Amount (INR ₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                ErpDropdownSelector(label = "Online Method", items = onlineMethods, selectedItem = method, itemLabel = { it.label }, onItemSelected = { method = it })
            }
        },
        confirmButton = {
            Button(onClick = { onInitiate(amountText, method) }, enabled = !isSubmitting, modifier = Modifier.testTag("create_online_order_button")) {
                Text("Create Pending Order")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun VerifyOnlineOrderDialog(
    session: UserSession,
    payment: FeePaymentRecord,
    isSubmitting: Boolean,
    onVerify: (gatewayPaymentId: String, signature: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var gwPaymentId by remember { mutableStateOf("") }
    var gwSig by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Server Payment Verification") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Order ID: ${payment.gatewayOrderId ?: payment.id}", style = MaterialTheme.typography.labelMedium)
                if (session.isSandbox) {
                    Text(
                        "Sandbox mode simulates the verify-payment-gateway Supabase Edge Function response. In production, HMAC-SHA256 verification runs exclusively server-side.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else {
                    OutlinedTextField(value = gwPaymentId, onValueChange = { gwPaymentId = it }, label = { Text("Gateway Payment ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = gwSig, onValueChange = { gwSig = it }, label = { Text("HMAC Signature") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            Button(onClick = { onVerify(gwPaymentId, gwSig) }, enabled = !isSubmitting) {
                Text(if (session.isSandbox) "Verify via Sandbox Server" else "Submit for Server Check")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
