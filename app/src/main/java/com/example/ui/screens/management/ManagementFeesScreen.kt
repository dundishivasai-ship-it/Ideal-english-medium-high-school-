package com.example.ui.screens.management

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.pdf.FeeReceiptPdfGenerator
import com.example.domain.model.FeeManagementState
import com.example.domain.model.FeePaymentRecord
import com.example.domain.model.ManagementDirectoryState
import com.example.domain.model.PaymentMethodOption
import com.example.domain.model.PaymentStatusOption
import com.example.domain.model.StudentFeeAccountItem
import com.example.domain.model.UserSession
import com.example.ui.components.ActionConfirmationDialog
import com.example.ui.components.EmptyManagementCard
import com.example.ui.components.ErpDropdownSelector
import com.example.ui.components.StatMetricCard
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.FeeManagementViewModel
import java.util.Locale

@Composable
fun ManagementFeesScreen(
    session: UserSession,
    feeState: FeeManagementState,
    directory: ManagementDirectoryState,
    viewModel: FeeManagementViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var collectTarget by remember { mutableStateOf<StudentFeeAccountItem?>(null) }
    var discountTarget by remember { mutableStateOf<StudentFeeAccountItem?>(null) }
    var refundTarget by remember { mutableStateOf<FeePaymentRecord?>(null) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var showAddStructureDialog by remember { mutableStateOf(false) }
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

    collectTarget?.let { acct ->
        RecordOfflinePaymentDialog(
            account = acct,
            isSubmitting = feeState.isSubmitting,
            onSave = { amount, method, notes ->
                viewModel.recordOfflinePayment(session, acct.id, acct.studentId, amount, method, notes) {
                    collectTarget = null
                }
            },
            onDismiss = { collectTarget = null },
        )
    }

    discountTarget?.let { acct ->
        EditDiscountDialog(
            account = acct,
            isSubmitting = feeState.isSubmitting,
            onSave = { discount ->
                viewModel.updateDiscount(session, acct.studentId, acct.academicYearId, acct.totalFeeInr, discount, acct.id) {
                    discountTarget = null
                }
            },
            onDismiss = { discountTarget = null },
        )
    }

    refundTarget?.let { pay ->
        ActionConfirmationDialog(
            title = "Issue Fee Refund?",
            message = "Refund ₹%,.0f for ${pay.studentName} (${pay.receiptNumber ?: pay.id})? This will increase their pending fee balance.".format(Locale.US, pay.amountInr),
            confirmLabel = "Confirm Refund",
            isDestructive = true,
            onConfirm = {
                refundTarget = null
                viewModel.refundPayment(session, pay.id, "Management refund issued")
            },
            onDismiss = { refundTarget = null },
        )
    }

    if (showAddCategoryDialog) {
        AddFeeCategoryDialog(
            isSubmitting = feeState.isSubmitting,
            onSave = { name, desc ->
                viewModel.createCategory(session, name, desc) { showAddCategoryDialog = false }
            },
            onDismiss = { showAddCategoryDialog = false },
        )
    }

    if (showAddStructureDialog) {
        AddFeeStructureDialog(
            directory = directory,
            feeState = feeState,
            isSubmitting = feeState.isSubmitting,
            onSave = { ayId, clsId, catId, amount, due ->
                viewModel.saveFeeStructure(session, ayId, clsId, catId, amount, due) { showAddStructureDialog = false }
            },
            onDismiss = { showAddStructureDialog = false },
        )
    }

    val filteredAccounts = remember(feeState.accounts, searchQuery) {
        feeState.accounts.filter {
            searchQuery.isBlank() ||
                it.studentName.contains(searchQuery, ignoreCase = true) ||
                it.admissionNumber.contains(searchQuery, ignoreCase = true) ||
                it.className.contains(searchQuery, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Fee Management (INR ₹)", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatMetricCard(
                    title = "Collected (₹)",
                    value = "₹%,.0f".format(Locale.US, feeState.totalCollectedInr),
                    subtitle = "Verified receipts",
                    icon = Icons.Filled.AccountBalanceWallet,
                    accentColor = EmeraldSuccess,
                    modifier = Modifier.weight(1f),
                )
                StatMetricCard(
                    title = "Pending (₹)",
                    value = "₹%,.0f".format(Locale.US, feeState.totalPendingInr),
                    subtitle = "Refunded ₹%,.0f".format(Locale.US, feeState.totalRefundedInr),
                    icon = Icons.Filled.PendingActions,
                    accentColor = AmberWarning,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = subTab == 0,
                        onClick = { subTab = 0 },
                        label = { Text("Student Accounts (${feeState.accounts.size})") },
                        modifier = Modifier.testTag("fee_tab_accounts"),
                    )
                }
                item {
                    FilterChip(
                        selected = subTab == 1,
                        onClick = { subTab = 1 },
                        label = { Text("Receipts & Refunds (${feeState.payments.size})") },
                        modifier = Modifier.testTag("fee_tab_payments"),
                    )
                }
                item {
                    FilterChip(
                        selected = subTab == 2,
                        onClick = { subTab = 2 },
                        label = { Text("Fee Structures (${feeState.structures.size})") },
                        modifier = Modifier.testTag("fee_tab_structures"),
                    )
                }
            }
        }

        when (subTab) {
            0 -> {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search student, admission #, or class") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("fee_search_input"),
                    )
                }
                if (filteredAccounts.isEmpty()) {
                    item { EmptyManagementCard("No student fee accounts found.") }
                } else {
                    items(filteredAccounts, key = { it.id }) { acct ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(acct.studentName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "${acct.admissionNumber} • Class ${acct.className}-${acct.sectionName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Surface(
                                        color = if (acct.pendingInr <= 0) EmeraldContainer else AmberContainer,
                                        shape = MaterialTheme.shapes.extraSmall,
                                    ) {
                                        Text(
                                            text = if (acct.pendingInr <= 0) "PAID" else "DUE ₹%,.0f".format(Locale.US, acct.pendingInr),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (acct.pendingInr <= 0) EmeraldSuccess else AmberWarning,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                Text(
                                    "Total: ₹%,.0f • Discount: ₹%,.0f • Paid: ₹%,.0f".format(Locale.US, acct.totalFeeInr, acct.discountInr, acct.paidInr),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { collectTarget = acct },
                                        enabled = acct.pendingInr > 0.0,
                                        modifier = Modifier.weight(1f).testTag("collect_fee_button_${acct.admissionNumber}"),
                                    ) {
                                        Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Collect Installment")
                                    }
                                    OutlinedButton(onClick = { discountTarget = acct }) {
                                        Text("Concession")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                if (feeState.payments.isEmpty()) {
                    item { EmptyManagementCard("No payment transactions recorded yet.") }
                } else {
                    items(feeState.payments, key = { it.id }) { pay ->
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
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${pay.studentName} • ₹%,.0f".format(Locale.US, pay.amountInr), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${pay.receiptNumber ?: "Pending Receipt"} • ${pay.paymentMethod.label} (${pay.paymentMode.label})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(pay.paidAtLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Surface(color = bg, shape = MaterialTheme.shapes.extraSmall) {
                                        Text(
                                            text = pay.status.label.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = fg,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (pay.status == PaymentStatusOption.VERIFIED) {
                                        OutlinedButton(
                                            onClick = {
                                                val acct = feeState.accounts.firstOrNull { it.id == pay.studentFeeAccountId }
                                                FeeReceiptPdfGenerator.printFeeReceipt(context, pay, acct)
                                            },
                                        ) {
                                            Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Print A4")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                pendingPdfPayment = pay
                                                saveReceiptPdfLauncher.launch("${pay.receiptNumber ?: "FeeReceipt"}.pdf")
                                            },
                                        ) {
                                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("PDF")
                                        }
                                        OutlinedButton(onClick = { refundTarget = pay }) {
                                            Icon(Icons.Filled.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Refund")
                                        }
                                    } else if (pay.status == PaymentStatusOption.PENDING && !session.isSandbox) {
                                        Text(
                                            "Awaiting server webhook signature verification.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmberWarning,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showAddCategoryDialog = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Fee Category")
                        }
                        Button(onClick = { showAddStructureDialog = true }, modifier = Modifier.weight(1f).testTag("add_fee_structure_button")) {
                            Icon(Icons.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Class Structure")
                        }
                    }
                }
                if (feeState.structures.isEmpty()) {
                    item { EmptyManagementCard("No class-wise fee structures configured yet.") }
                } else {
                    items(feeState.structures, key = { it.id }) { fs ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Class ${fs.className} • ${fs.categoryName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("${fs.academicYearName} • Due: ${fs.dueDate ?: "Not set"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("₹%,.0f".format(Locale.US, fs.amountInr), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordOfflinePaymentDialog(
    account: StudentFeeAccountItem,
    isSubmitting: Boolean,
    onSave: (amount: String, method: PaymentMethodOption, notes: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var amountText by remember { mutableStateOf(account.pendingInr.toInt().toString()) }
    var method by remember { mutableStateOf(PaymentMethodOption.CASH) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Fee Payment") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${account.studentName} (Pending: ₹%,.0f)".format(Locale.US, account.pendingInr), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount Paid (INR ₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("offline_payment_amount_input"),
                )
                ErpDropdownSelector(
                    label = "Payment Method",
                    items = PaymentMethodOption.entries,
                    selectedItem = method,
                    itemLabel = { it.label },
                    onItemSelected = { method = it },
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Installment / Reference Notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(amountText, method, notes) }, enabled = !isSubmitting, modifier = Modifier.testTag("confirm_offline_payment_button")) {
                Text("Verify & Issue Receipt")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun EditDiscountDialog(
    account: StudentFeeAccountItem,
    isSubmitting: Boolean,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var discountText by remember { mutableStateOf(account.discountInr.toInt().toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Fee Concession (INR ₹)") },
        text = {
            OutlinedTextField(
                value = discountText,
                onValueChange = { discountText = it },
                label = { Text("Discount Amount (Max ₹${account.totalFeeInr.toInt()})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { Button(onClick = { onSave(discountText) }, enabled = !isSubmitting) { Text("Update") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun AddFeeCategoryDialog(
    isSubmitting: Boolean,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Fee Category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Category Name (e.g., Transport Fee)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { onSave(name, desc) }, enabled = !isSubmitting) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun AddFeeStructureDialog(
    directory: ManagementDirectoryState,
    feeState: FeeManagementState,
    isSubmitting: Boolean,
    onSave: (ayId: String, classId: String, catId: String, amount: String, dueDate: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var ayId by remember { mutableStateOf(directory.academicYears.firstOrNull { it.isActive }?.id ?: directory.academicYears.firstOrNull()?.id.orEmpty()) }
    var classId by remember { mutableStateOf(directory.classes.firstOrNull()?.id.orEmpty()) }
    var catId by remember { mutableStateOf(feeState.categories.firstOrNull()?.id.orEmpty()) }
    var amount by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configure Class Fee Structure") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ErpDropdownSelector(label = "Academic Year", items = directory.academicYears, selectedItem = directory.academicYears.firstOrNull { it.id == ayId }, itemLabel = { it.name }, onItemSelected = { ayId = it.id })
                ErpDropdownSelector(label = "Class", items = directory.classes, selectedItem = directory.classes.firstOrNull { it.id == classId }, itemLabel = { it.name }, onItemSelected = { classId = it.id })
                ErpDropdownSelector(label = "Fee Category", items = feeState.categories, selectedItem = feeState.categories.firstOrNull { it.id == catId }, itemLabel = { it.name }, onItemSelected = { catId = it.id })
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount (INR ₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it },
                    label = { Text("Due Date (YYYY-MM-DD, optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { Button(onClick = { onSave(ayId, classId, catId, amount, dueDate) }, enabled = !isSubmitting) { Text("Save Structure") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
