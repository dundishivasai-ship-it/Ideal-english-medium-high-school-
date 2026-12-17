package com.example.ui.screens.management

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.pdf.TransferCertificatePdfGenerator
import com.example.domain.model.ManagementDirectoryState
import com.example.domain.model.SchoolSettingsConfig
import com.example.domain.model.StudentRecord
import com.example.domain.model.StudentStatus
import com.example.domain.model.TransferCertificateDraft
import com.example.domain.model.TransferCertificateRecord
import com.example.domain.model.UserSession
import com.example.ui.components.ActionConfirmationDialog
import com.example.ui.components.StatMetricCard
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.ManagementDirectoryViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class TcFilterMode(val label: String) {
    ACTIVE("Active Students"),
    TRANSFERRED("Transferred (TC)"),
    ARCHIVED("Archived"),
    ALL("All Records"),
}

@Composable
fun ManagementTransferCertificateScreen(
    session: UserSession,
    directory: ManagementDirectoryState,
    schoolSettings: SchoolSettingsConfig,
    viewModel: ManagementDirectoryViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(TcFilterMode.ACTIVE) }

    var viewingStudent by remember { mutableStateOf<StudentRecord?>(null) }
    var issuingForStudent by remember { mutableStateOf<StudentRecord?>(null) }
    var pendingConfirmTransfer by remember { mutableStateOf<Pair<StudentRecord, TransferCertificateDraft>?>(null) }
    var justIssuedTc by remember { mutableStateOf<TransferCertificateRecord?>(null) }
    var pendingPdfExportTc by remember { mutableStateOf<TransferCertificateRecord?>(null) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        val tc = pendingPdfExportTc
        pendingPdfExportTc = null
        if (uri != null && tc != null) {
            TransferCertificatePdfGenerator.writeTransferCertificatePdfToUri(context, uri, tc, schoolSettings)
                .onSuccess {
                    Toast.makeText(context, "Saved TC PDF (${tc.tcNumber})", Toast.LENGTH_SHORT).show()
                }
                .onFailure {
                    Toast.makeText(context, it.localizedMessage ?: "Failed to save TC PDF.", Toast.LENGTH_SHORT).show()
                }
        }
    }

    val activeCount = remember(directory.students) { directory.students.count { it.status == StudentStatus.ACTIVE } }
    val transferredCount = remember(directory.students) { directory.students.count { it.status == StudentStatus.TRANSFERRED } }
    val archivedCount = remember(directory.students) { directory.students.count { it.status == StudentStatus.ARCHIVED } }

    val filteredStudents = remember(directory.students, searchQuery, filterMode) {
        directory.students.filter { stu ->
            val matchesFilter = when (filterMode) {
                TcFilterMode.ACTIVE -> stu.status == StudentStatus.ACTIVE
                TcFilterMode.TRANSFERRED -> stu.status == StudentStatus.TRANSFERRED
                TcFilterMode.ARCHIVED -> stu.status == StudentStatus.ARCHIVED || stu.status == StudentStatus.TRANSFERRED
                TcFilterMode.ALL -> true
            }
            val matchesQuery = searchQuery.isBlank() ||
                stu.fullName.contains(searchQuery, ignoreCase = true) ||
                stu.admissionNumber.contains(searchQuery, ignoreCase = true) ||
                (stu.transferCertificate?.tcNumber?.contains(searchQuery, ignoreCase = true) == true)
            matchesFilter && matchesQuery
        }
    }

    // Student Profile & Preserved Historical Records Dialog
    viewingStudent?.let { stu ->
        val latestStudent = directory.students.firstOrNull { it.id == stu.id } ?: stu
        StudentDetailDialog(
            student = latestStudent,
            history = directory.selectedStudentHistory,
            historicalSnapshot = directory.selectedStudentSnapshot?.takeIf { it.studentId == latestStudent.id },
            onEdit = null,
            onToggleArchive = if (latestStudent.status == StudentStatus.TRANSFERRED) {
                null
            } else {
                {
                    viewingStudent = null
                    viewModel.setStudentArchived(session, latestStudent.id, !latestStudent.isArchived)
                }
            },
            onPromote = null,
            onIssueTc = if (latestStudent.isActiveEnrollment) {
                {
                    viewingStudent = null
                    issuingForStudent = latestStudent
                }
            } else null,
            onPrintTc = latestStudent.transferCertificate?.let { tc ->
                { TransferCertificatePdfGenerator.printTransferCertificate(context, tc, schoolSettings) }
            },
            onSaveTcPdf = latestStudent.transferCertificate?.let { tc ->
                {
                    pendingPdfExportTc = tc
                    val safeNo = tc.tcNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
                    savePdfLauncher.launch("TC_${latestStudent.admissionNumber}_$safeNo.pdf")
                }
            },
            onDismiss = { viewingStudent = null },
        )
    }

    // Issue Transfer Certificate Form Dialog
    issuingForStudent?.let { stu ->
        IssueTransferCertificateDialog(
            student = stu,
            suggestedTcNumber = viewModel.nextTcNumber(),
            principalName = schoolSettings.principalName,
            isSubmitting = directory.isSubmitting,
            onReviewAndConfirm = { draft ->
                issuingForStudent = null
                pendingConfirmTransfer = stu to draft
            },
            onDismiss = { issuingForStudent = null },
        )
    }

    // Mandatory Confirmation Dialog BEFORE transferring a student
    pendingConfirmTransfer?.let { (stu, draft) ->
        ActionConfirmationDialog(
            title = "Confirm Student Transfer & Issue TC?",
            message = buildString {
                append("You are about to issue Transfer Certificate ${draft.tcNumber} for ${stu.fullName} (${stu.admissionNumber}).\n\n")
                append("• Status changes to Transferred (soft-archived; never permanently deleted).\n")
                append("• Automatically removed from active class lists, attendance rosters, and exam mark sheets.\n")
                append("• Parent portal active access for this student will be restricted.\n")
                append("• All historical attendance, exam, fee, and payment records remain preserved for audit.")
            },
            confirmLabel = "Confirm Transfer & Issue TC",
            isDestructive = true,
            onConfirm = {
                pendingConfirmTransfer = null
                viewModel.issueTransferCertificate(
                    session = session,
                    draft = draft,
                    student = stu,
                    principalName = schoolSettings.principalName,
                ) { issuedRecord ->
                    justIssuedTc = issuedRecord
                }
            },
            onDismiss = { pendingConfirmTransfer = null },
        )
    }

    // Post-Issuance TC PDF Action Dialog
    justIssuedTc?.let { tc ->
        AlertDialog(
            onDismissRequest = { justIssuedTc = null },
            icon = {
                Icon(
                    imageVector = Icons.Filled.AssignmentTurnedIn,
                    contentDescription = null,
                    tint = EmeraldSuccess,
                )
            },
            title = { Text("Transfer Certificate Issued", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${tc.studentName} (${tc.admissionNumber}) has been marked as Transferred.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "TC Number: ${tc.tcNumber}\nIssue Date: ${tc.issueDate} • Leaving Date: ${tc.leavingDate}\nSigned by Principal: ${tc.principalNameSnapshot}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                TransferCertificatePdfGenerator.printTransferCertificate(context, tc, schoolSettings)
                            },
                            modifier = Modifier.weight(1f).testTag("print_issued_tc_button"),
                        ) {
                            Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Print PDF")
                        }
                        OutlinedButton(
                            onClick = {
                                pendingPdfExportTc = tc
                                val safeNo = tc.tcNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
                                savePdfLauncher.launch("TC_${tc.admissionNumber}_$safeNo.pdf")
                            },
                            modifier = Modifier.weight(1f).testTag("save_issued_tc_button"),
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save PDF")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { justIssuedTc = null }) { Text("Done") }
            },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Student Transfer & TC Management",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Issue Transfer Certificates, print A4 TC PDFs, and inspect archived student histories.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Soft-Archive Protection Active: Student records are never permanently deleted. Historical attendance, exams, fees, and payments stay searchable by authorized Management.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatMetricCard(
                    title = "Active Enrolled",
                    value = activeCount.toString(),
                    subtitle = "Eligible for TC",
                    icon = Icons.Filled.Person,
                    accentColor = EmeraldSuccess,
                    modifier = Modifier.weight(1f),
                )
                StatMetricCard(
                    title = "Transferred (TC)",
                    value = transferredCount.toString(),
                    subtitle = "$archivedCount other archived",
                    icon = Icons.Filled.Description,
                    accentColor = AmberWarning,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search student name, admission no, or TC no") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("tc_search_input"),
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TcFilterMode.entries) { mode ->
                    FilterChip(
                        selected = filterMode == mode,
                        onClick = { filterMode = mode },
                        label = { Text(mode.label) },
                        modifier = Modifier.testTag("tc_filter_${mode.name.lowercase()}"),
                    )
                }
            }
        }

        if (filteredStudents.isEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text(
                        text = when (filterMode) {
                            TcFilterMode.TRANSFERRED -> "No Transfer Certificates issued yet. Switch to 'Active Students' to issue a TC."
                            else -> "No student records match your search query."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        } else {
            items(filteredStudents, key = { it.id }) { stu ->
                val tc = stu.transferCertificate
                val (badgeBg, badgeFg) = when (stu.status) {
                    StudentStatus.ACTIVE -> EmeraldContainer to EmeraldSuccess
                    StudentStatus.TRANSFERRED -> CrimsonContainer to CrimsonError
                    StudentStatus.ARCHIVED -> AmberContainer to AmberWarning
                }
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable {
                            viewModel.loadStudentSnapshot(session, stu)
                            viewingStudent = stu
                        }
                        .testTag("tc_student_card_${stu.admissionNumber}"),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stu.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${stu.admissionNumber} • Class ${stu.className}-${stu.sectionName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(color = badgeBg, shape = MaterialTheme.shapes.extraSmall) {
                                Text(
                                    text = stu.status.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeFg,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }

                        if (tc != null) {
                            HorizontalDivider()
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "TC No: ${tc.tcNumber} • Issued: ${tc.issueDate} • Left: ${tc.leavingDate}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "Reason: ${tc.reasonForLeaving} • Conduct: ${tc.conduct}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.loadStudentSnapshot(session, stu)
                                        viewingStudent = stu
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("View Archive")
                                }
                                Button(
                                    onClick = {
                                        TransferCertificatePdfGenerator.printTransferCertificate(context, tc, schoolSettings)
                                    },
                                    modifier = Modifier.weight(1f).testTag("tc_print_btn_${stu.admissionNumber}"),
                                ) {
                                    Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Print TC")
                                }
                                OutlinedButton(
                                    onClick = {
                                        pendingPdfExportTc = tc
                                        val safeNo = tc.tcNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
                                        savePdfLauncher.launch("TC_${stu.admissionNumber}_$safeNo.pdf")
                                    },
                                    modifier = Modifier.testTag("tc_save_pdf_btn_${stu.admissionNumber}"),
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = "Save TC PDF", modifier = Modifier.size(16.dp))
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.loadStudentSnapshot(session, stu)
                                        viewingStudent = stu
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Open Profile")
                                }
                                if (stu.isActiveEnrollment) {
                                    Button(
                                        onClick = { issuingForStudent = stu },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                        modifier = Modifier.weight(1f).testTag("issue_tc_btn_${stu.admissionNumber}"),
                                    ) {
                                        Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Issue TC")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IssueTransferCertificateDialog(
    student: StudentRecord,
    suggestedTcNumber: String,
    principalName: String,
    isSubmitting: Boolean,
    onReviewAndConfirm: (TransferCertificateDraft) -> Unit,
    onDismiss: () -> Unit,
) {
    val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var tcNumber by remember(suggestedTcNumber) { mutableStateOf(suggestedTcNumber) }
    var issueDate by remember { mutableStateOf(todayIso) }
    var leavingDate by remember { mutableStateOf(todayIso) }
    var reason by remember { mutableStateOf("Parent Transfer / Relocation") }
    var conduct by remember { mutableStateOf("Good") }
    var remarks by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val quickReasons = listOf(
        "Parent Transfer / Relocation",
        "Completed Schooling",
        "Higher Studies",
        "Personal / Family Reasons",
    )
    val conductOptions = listOf("Excellent", "Very Good", "Good", "Satisfactory")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Issue Transfer Certificate (TC)", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "${student.fullName} • ${student.admissionNumber} (${student.className}-${student.sectionName})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = tcNumber,
                    onValueChange = { tcNumber = it; validationError = null },
                    label = { Text("TC Number *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tc_number_input"),
                )
                OutlinedTextField(
                    value = issueDate,
                    onValueChange = { issueDate = it; validationError = null },
                    label = { Text("TC Issue Date (YYYY-MM-DD) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tc_issue_date_input"),
                )
                OutlinedTextField(
                    value = leavingDate,
                    onValueChange = { leavingDate = it; validationError = null },
                    label = { Text("Date of Leaving School (YYYY-MM-DD) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tc_leaving_date_input"),
                )

                Text("Reason for Leaving *", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(quickReasons) { preset ->
                        FilterChip(
                            selected = reason.equals(preset, ignoreCase = true),
                            onClick = { reason = preset; validationError = null },
                            label = { Text(preset) },
                        )
                    }
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it; validationError = null },
                    label = { Text("Reason Details *") },
                    modifier = Modifier.fillMaxWidth().testTag("tc_reason_input"),
                )

                Text("General Conduct & Character", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(conductOptions) { opt ->
                        FilterChip(
                            selected = conduct == opt,
                            onClick = { conduct = opt },
                            label = { Text(opt) },
                        )
                    }
                }

                OutlinedTextField(
                    value = remarks,
                    onValueChange = { remarks = it },
                    label = { Text("Additional Remarks (Optional)") },
                    modifier = Modifier.fillMaxWidth().testTag("tc_remarks_input"),
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(
                        text = "Signatory Principal on TC PDF: $principalName",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                    )
                }

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (tcNumber.isBlank() || issueDate.isBlank() || leavingDate.isBlank() || reason.isBlank()) {
                        validationError = "TC Number, Issue Date, Leaving Date, and Reason are required."
                    } else {
                        onReviewAndConfirm(
                            TransferCertificateDraft(
                                studentId = student.id,
                                tcNumber = tcNumber.trim(),
                                issueDate = issueDate.trim(),
                                leavingDate = leavingDate.trim(),
                                reasonForLeaving = reason.trim(),
                                conduct = conduct.trim().ifBlank { "Good" },
                                remarks = remarks.trim(),
                            )
                        )
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("tc_review_confirm_button"),
            ) {
                Text("Review & Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
