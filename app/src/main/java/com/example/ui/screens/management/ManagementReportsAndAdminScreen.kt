package com.example.ui.screens.management

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.example.core.export.ErpReportExporter
import com.example.core.security.PhoneNumberNormalizer
import com.example.domain.model.AdminReportsState
import com.example.domain.model.ErpReportType
import com.example.domain.model.FeeManagementState
import com.example.domain.model.GradeBand
import com.example.domain.model.ManagementDirectoryState
import com.example.domain.model.NewUserAccountDraft
import com.example.domain.model.SchoolSettingsConfig
import com.example.domain.model.UserRole
import com.example.domain.model.UserSession
import com.example.ui.components.ActionConfirmationDialog
import com.example.ui.components.AnnouncementCard
import com.example.ui.components.ErpDropdownSelector
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.AdminReportsViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManagementReportsAndAdminScreen(
    session: UserSession,
    adminState: AdminReportsState,
    feeState: FeeManagementState,
    directory: ManagementDirectoryState,
    viewModel: AdminReportsViewModel,
    initialSubTab: Int = 0,
    onPrincipalNameSynced: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }
    var showAnnouncementDialog by remember { mutableStateOf(false) }
    var showCreateAccountDialog by remember { mutableStateOf(false) }
    var roleChangeTarget by remember { mutableStateOf<Pair<String, UserRole>?>(null) }

    LaunchedEffect(Unit) {
        if (adminState.activeReport == null) {
            viewModel.generateReport(ErpReportType.DAILY_FEE_COLLECTION, feeState, directory)
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val report = adminState.activeReport
        if (uri != null && report != null) {
            ErpReportExporter.writeCsvToUri(context, uri, report)
                .onSuccess { viewModel.postMessage("Exported CSV: ${report.reportType.fileSlug}.csv") }
        }
    }

    if (showAnnouncementDialog) {
        PublishAnnouncementDialog(
            isSubmitting = adminState.isSubmitting,
            onPublish = { title, body, target ->
                viewModel.publishAnnouncement(session, title, body, target) { showAnnouncementDialog = false }
            },
            onDismiss = { showAnnouncementDialog = false },
        )
    }

    if (showCreateAccountDialog) {
        CreateAuthorizedAccountDialog(
            isSubmitting = adminState.isSubmitting,
            onCreate = { draft ->
                viewModel.createAuthorizedAccount(session, draft) { showCreateAccountDialog = false }
            },
            onDismiss = { showCreateAccountDialog = false },
        )
    }

    roleChangeTarget?.let { (roleId, targetRole) ->
        ActionConfirmationDialog(
            title = "Change User Role Permission?",
            message = "Update this account's ERP role to ${targetRole.displayLabel}? Role Level Security enforces access immediately.",
            confirmLabel = "Update Role",
            onConfirm = {
                roleChangeTarget = null
                viewModel.updateUserRole(session, roleId, targetRole)
            },
            onDismiss = { roleChangeTarget = null },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Reports, Settings & Security", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(selected = subTab == 0, onClick = { subTab = 0 }, label = { Text("Reports & Export") }, modifier = Modifier.testTag("admin_tab_reports")) }
                item { FilterChip(selected = subTab == 1, onClick = { subTab = 1 }, label = { Text("Announcements") }, modifier = Modifier.testTag("admin_tab_announcements")) }
                item { FilterChip(selected = subTab == 2, onClick = { subTab = 2 }, label = { Text("School Settings") }, modifier = Modifier.testTag("admin_tab_settings")) }
                item { FilterChip(selected = subTab == 3, onClick = { subTab = 3 }, label = { Text("Permissions & Audit") }, modifier = Modifier.testTag("admin_tab_security")) }
            }
        }

        when (subTab) {
            0 -> {
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ErpReportType.entries.forEach { rt ->
                            FilterChip(
                                selected = adminState.activeReport?.reportType == rt,
                                onClick = { viewModel.generateReport(rt, feeState, directory) },
                                label = { Text(rt.title) },
                            )
                        }
                    }
                }
                val report = adminState.activeReport
                if (report != null) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(report.reportType.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(report.summaryLine, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { exportCsvLauncher.launch("${report.reportType.fileSlug}.csv") },
                                        modifier = Modifier.weight(1f).testTag("export_csv_button"),
                                    ) {
                                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Export CSV / Excel")
                                    }
                                    OutlinedButton(
                                        onClick = { ErpReportExporter.printReportPdf(context, report) },
                                        modifier = Modifier.weight(1f).testTag("export_pdf_button"),
                                    ) {
                                        Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Print / Save PDF")
                                    }
                                }
                                HorizontalDivider()
                                Text(report.headers.joinToString(" | "), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                if (report.rows.isEmpty()) {
                                    Text("No records match this report filter yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    report.rows.take(15).forEach { row ->
                                        Text(row.joinToString(" • "), style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    Button(onClick = { showAnnouncementDialog = true }, modifier = Modifier.testTag("publish_announcement_button")) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Publish Announcement")
                    }
                }
                items(adminState.announcements, key = { it.id }) { ann ->
                    AnnouncementCard(ann)
                }
            }

            2 -> {
                val settings = adminState.schoolSettings ?: SchoolSettingsConfig(
                    id = "settings-default",
                    schoolName = "Ideal English Medium High School",
                    principalName = "Dr. Ananya Rao",
                    medium = "English",
                    currencyCode = "INR",
                    currencySymbol = "₹",
                    address = "",
                    phone = "",
                    email = "",
                    gradeScale = emptyList(),
                )
                item {
                    SchoolSettingsEditorCard(
                        settings = settings,
                        isSubmitting = adminState.isSubmitting,
                        onSave = { viewModel.saveSchoolSettings(session, it, onPrincipalNameSynced) },
                    )
                }
            }

            else -> {
                item {
                    Text("Security & Deployment Verification", style = MaterialTheme.typography.titleMedium)
                }
                items(adminState.securityChecks, key = { it.id }) { chk ->
                    Card(
                        shape = MaterialTheme.shapes.small,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (chk.passed) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                                contentDescription = null,
                                tint = if (chk.passed) EmeraldSuccess else AmberWarning,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(chk.title, style = MaterialTheme.typography.titleSmall)
                                Text(chk.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Authorized Accounts & RBAC", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Management creates and authorizes +91 mobile login accounts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(
                            onClick = { showCreateAccountDialog = true },
                            modifier = Modifier.testTag("create_authorized_account_button"),
                        ) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Authorize User")
                        }
                    }
                }
                items(adminState.permissions, key = { it.roleId }) { perm ->
                    Card(
                        shape = MaterialTheme.shapes.small,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(perm.fullName, style = MaterialTheme.typography.titleSmall)
                                    val contactLabel = buildString {
                                        if (perm.mobileNumber.isNotBlank()) {
                                            append(PhoneNumberNormalizer.formatDisplay(perm.mobileNumber))
                                        }
                                        if (perm.email.isNotBlank()) {
                                            if (isNotEmpty()) append(" • ")
                                            append(perm.email)
                                        }
                                    }.ifBlank { perm.userId }
                                    Text(contactLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.extraSmall) {
                                    Text(
                                        text = perm.role.displayLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    color = if (perm.isActive) EmeraldContainer else CrimsonContainer,
                                    shape = MaterialTheme.shapes.extraSmall,
                                ) {
                                    Text(
                                        text = if (perm.isActive) "AUTHORIZED" else "SUSPENDED",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (perm.isActive) EmeraldSuccess else CrimsonError,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                                if (perm.userId != session.userId) {
                                    TextButton(
                                        onClick = {
                                            viewModel.setAccountActive(session, perm.roleId, perm.userId, !perm.isActive)
                                        },
                                        modifier = Modifier.testTag("toggle_account_active_${perm.roleId}"),
                                    ) {
                                        Text(if (perm.isActive) "Suspend" else "Authorize")
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Audit Trail", style = MaterialTheme.typography.titleMedium)
                }
                items(adminState.auditLogs, key = { it.id }) { log ->
                    Card(
                        shape = MaterialTheme.shapes.small,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(log.action, style = MaterialTheme.typography.bodyMedium)
                                Text("Entity: ${log.entityType}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(log.timestampLabel, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SchoolSettingsEditorCard(
    settings: SchoolSettingsConfig,
    isSubmitting: Boolean,
    onSave: (SchoolSettingsConfig) -> Unit,
) {
    var name by remember(settings.id, settings.schoolName) { mutableStateOf(settings.schoolName) }
    var principalName by remember(settings.id, settings.principalName) { mutableStateOf(settings.principalName) }
    var address by remember(settings.id, settings.address) { mutableStateOf(settings.address) }
    var phone by remember(settings.id, settings.phone) { mutableStateOf(settings.phone) }
    var email by remember(settings.id, settings.email) { mutableStateOf(settings.email) }
    var gradeText by remember(settings.id, settings.gradeScale) {
        mutableStateOf(settings.gradeScale.joinToString(", ") { "${it.label}:${it.minPercentage.toInt()}" })
    }

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("School Profile, Principal & Grade Scale", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            OutlinedTextField(
                value = principalName,
                onValueChange = { principalName = it },
                label = { Text("Principal Name * (shown on TC, Reports & Receipts)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("principal_name_input"),
            )
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("School Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Campus Address") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Office Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Official Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                value = gradeText,
                onValueChange = { gradeText = it },
                label = { Text("Grade Bands (Grade:Min%, e.g., A+:90, A:80, B:60)") },
                modifier = Modifier.fillMaxWidth(),
            )
            Surface(color = EmeraldContainer, shape = MaterialTheme.shapes.extraSmall) {
                Text(
                    "Medium: ${settings.medium} • Currency: ${settings.currencyCode} (${settings.currencySymbol})",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldSuccess,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
            Button(
                onClick = {
                    val parsedBands = gradeText.split(",").mapNotNull { token ->
                        val parts = token.trim().split(":")
                        val pct = parts.getOrNull(1)?.trim()?.toDoubleOrNull()
                        if (parts.size == 2 && parts[0].isNotBlank() && pct != null) {
                            GradeBand(parts[0].trim(), pct)
                        } else null
                    }
                    onSave(
                        settings.copy(
                            schoolName = name,
                            principalName = principalName,
                            address = address,
                            phone = phone,
                            email = email,
                            gradeScale = parsedBands,
                        )
                    )
                },
                enabled = !isSubmitting,
                modifier = Modifier.fillMaxWidth().testTag("save_school_settings_button"),
            ) {
                Text("Save School Settings")
            }
        }
    }
}

@Composable
private fun CreateAuthorizedAccountDialog(
    isSubmitting: Boolean,
    onCreate: (NewUserAccountDraft) -> Unit,
    onDismiss: () -> Unit,
) {
    var fullName by remember { mutableStateOf("") }
    var mobileDigits by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(UserRole.TEACHER) }
    var initialPassword by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create & Authorize Account", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Users log in directly with their registered +91 mobile number and password (no OTP required per login).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_account_name_input"),
                )
                OutlinedTextField(
                    value = mobileDigits,
                    onValueChange = { raw -> mobileDigits = raw.filter { it.isDigit() }.take(10) },
                    label = { Text("Registered Mobile Number *") },
                    prefix = { Text("+91 ", fontWeight = FontWeight.Bold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_account_mobile_input"),
                )
                ErpDropdownSelector(
                    label = "Authorized Role *",
                    items = UserRole.entries,
                    selectedItem = role,
                    itemLabel = { it.displayLabel },
                    onItemSelected = { role = it },
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = initialPassword,
                    onValueChange = { initialPassword = it },
                    label = { Text("Initial Password * (8+ chars, upper, lower, digit)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_account_password_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(
                        NewUserAccountDraft(
                            fullName = fullName.trim(),
                            mobileNumber = "+91$mobileDigits",
                            email = email.trim(),
                            role = role,
                            initialPassword = initialPassword,
                        )
                    )
                },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("confirm_create_account_button"),
            ) {
                Text(if (isSubmitting) "Creating..." else "Create & Authorize")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun PublishAnnouncementDialog(
    isSubmitting: Boolean,
    onPublish: (title: String, body: String, targetRole: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("all") }
    val targets = listOf("all", "management", "teacher", "parent")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publish School Announcement") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Headline *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Notice Message *") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                ErpDropdownSelector(label = "Target Audience", items = targets, selectedItem = target, itemLabel = { it.replaceFirstChar { c -> c.uppercase() } }, onItemSelected = { target = it })
            }
        },
        confirmButton = { Button(onClick = { onPublish(title, body, target) }, enabled = !isSubmitting) { Text("Publish") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
