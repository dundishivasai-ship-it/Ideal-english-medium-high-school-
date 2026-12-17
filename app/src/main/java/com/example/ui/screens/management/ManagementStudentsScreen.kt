package com.example.ui.screens.management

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.example.core.pdf.TransferCertificatePdfGenerator
import com.example.data.sandbox.Phase5And6SandboxStore
import com.example.domain.model.ManagementDirectoryState
import com.example.domain.model.SchoolSettingsConfig
import com.example.domain.model.StudentDraft
import com.example.domain.model.StudentRecord
import com.example.domain.model.StudentStatus
import com.example.domain.model.TransferCertificateDraft
import com.example.domain.model.TransferCertificateRecord
import com.example.domain.model.UserSession
import com.example.ui.components.ActionConfirmationDialog
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.ManagementDirectoryViewModel

@Composable
fun ManagementStudentsScreen(
    session: UserSession,
    directory: ManagementDirectoryState,
    viewModel: ManagementDirectoryViewModel,
    schoolSettings: SchoolSettingsConfig = Phase5And6SandboxStore.getSchoolSettings(),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedClassId by remember { mutableStateOf<String?>(null) }
    var showArchived by remember { mutableStateOf(false) }
    var currentPage by remember { mutableIntStateOf(0) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }

    var editingDraft by remember { mutableStateOf<StudentDraft?>(null) }
    var viewingStudent by remember { mutableStateOf<StudentRecord?>(null) }
    var archiveConfirmStudent by remember { mutableStateOf<StudentRecord?>(null) }
    var promoteTargets by remember { mutableStateOf<List<StudentRecord>?>(null) }
    var issuingTcForStudent by remember { mutableStateOf<StudentRecord?>(null) }
    var pendingConfirmTransfer by remember { mutableStateOf<Pair<StudentRecord, TransferCertificateDraft>?>(null) }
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
                    Toast.makeText(context, it.localizedMessage ?: "Unable to save TC PDF.", Toast.LENGTH_SHORT).show()
                }
        }
    }

    val filtered = remember(directory.students, searchQuery, selectedClassId, showArchived) {
        directory.students.filter { stu ->
            val matchesArchive = if (showArchived) !stu.isActiveEnrollment else stu.isActiveEnrollment
            val matchesClass = selectedClassId == null || stu.classId == selectedClassId
            val matchesSearch = searchQuery.isBlank() ||
                stu.fullName.contains(searchQuery, ignoreCase = true) ||
                stu.admissionNumber.contains(searchQuery, ignoreCase = true) ||
                stu.parentMobile.contains(searchQuery, ignoreCase = true) ||
                (stu.transferCertificate?.tcNumber?.contains(searchQuery, ignoreCase = true) == true)
            matchesArchive && matchesClass && matchesSearch
        }
    }

    val pageSize = 5
    val totalPages = ((filtered.size - 1).coerceAtLeast(0) / pageSize) + 1
    val safePage = currentPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
    val pagedStudents = remember(filtered, safePage) {
        val from = safePage * pageSize
        val to = (from + pageSize).coerceAtMost(filtered.size)
        if (from < to) filtered.subList(from, to) else emptyList()
    }

    editingDraft?.let { draft ->
        StudentAdmissionDialog(
            initialDraft = draft,
            directory = directory,
            isSubmitting = directory.isSubmitting,
            onSave = { updated ->
                viewModel.saveStudent(session, updated) { editingDraft = null }
            },
            onDismiss = { editingDraft = null },
        )
    }

    viewingStudent?.let { stu ->
        val latest = directory.students.firstOrNull { it.id == stu.id } ?: stu
        StudentDetailDialog(
            student = latest,
            history = directory.selectedStudentHistory,
            historicalSnapshot = directory.selectedStudentSnapshot?.takeIf { it.studentId == latest.id },
            onEdit = {
                viewingStudent = null
                editingDraft = StudentDraft(
                    id = latest.id,
                    admissionNumber = latest.admissionNumber,
                    fullName = latest.fullName,
                    dateOfBirth = latest.dateOfBirth,
                    gender = latest.gender,
                    classId = latest.classId,
                    sectionId = latest.sectionId,
                    academicYearId = latest.academicYearId,
                    admissionDate = latest.admissionDate,
                    photoUrl = latest.photoUrl,
                    parentName = latest.parentName,
                    parentMobile = latest.parentMobile,
                    address = latest.address,
                    emergencyContact = latest.emergencyContact,
                    previousSchool = latest.previousSchool,
                )
            },
            onToggleArchive = if (latest.status == StudentStatus.TRANSFERRED) {
                null
            } else {
                {
                    viewingStudent = null
                    archiveConfirmStudent = latest
                }
            },
            onPromote = {
                viewingStudent = null
                promoteTargets = listOf(latest)
            },
            onIssueTc = if (latest.isActiveEnrollment) {
                {
                    viewingStudent = null
                    issuingTcForStudent = latest
                }
            } else null,
            onPrintTc = latest.transferCertificate?.let { tc ->
                { TransferCertificatePdfGenerator.printTransferCertificate(context, tc, schoolSettings) }
            },
            onSaveTcPdf = latest.transferCertificate?.let { tc ->
                {
                    pendingPdfExportTc = tc
                    val safeNo = tc.tcNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
                    savePdfLauncher.launch("TC_${latest.admissionNumber}_$safeNo.pdf")
                }
            },
            onDismiss = { viewingStudent = null },
        )
    }

    issuingTcForStudent?.let { stu ->
        IssueTransferCertificateDialog(
            student = stu,
            suggestedTcNumber = viewModel.nextTcNumber(),
            principalName = schoolSettings.principalName,
            isSubmitting = directory.isSubmitting,
            onReviewAndConfirm = { draft ->
                issuingTcForStudent = null
                pendingConfirmTransfer = stu to draft
            },
            onDismiss = { issuingTcForStudent = null },
        )
    }

    pendingConfirmTransfer?.let { (stu, draft) ->
        ActionConfirmationDialog(
            title = "Confirm Student Transfer & Issue TC?",
            message = "Issue Transfer Certificate ${draft.tcNumber} for ${stu.fullName} (${stu.admissionNumber})?\n\nThe student will be marked Transferred, removed from active class/attendance lists, and parent portal access for this student will be restricted. Historical attendance, exam, and fee records will be preserved.",
            confirmLabel = "Confirm Transfer",
            isDestructive = true,
            onConfirm = {
                pendingConfirmTransfer = null
                viewModel.issueTransferCertificate(
                    session = session,
                    draft = draft,
                    student = stu,
                    principalName = schoolSettings.principalName,
                ) { issued ->
                    TransferCertificatePdfGenerator.printTransferCertificate(context, issued, schoolSettings)
                }
            },
            onDismiss = { pendingConfirmTransfer = null },
        )
    }

    archiveConfirmStudent?.let { stu ->
        ActionConfirmationDialog(
            title = if (stu.isArchived) "Restore Student Record?" else "Archive Student Record?",
            message = if (stu.isArchived) {
                "Restore ${stu.fullName} (${stu.admissionNumber}) to active enrollment?"
            } else {
                "Archive ${stu.fullName} (${stu.admissionNumber})? Historical academic records will be preserved."
            },
            confirmLabel = if (stu.isArchived) "Restore" else "Archive",
            isDestructive = !stu.isArchived,
            onConfirm = {
                archiveConfirmStudent = null
                viewModel.setStudentArchived(session, stu.id, !stu.isArchived)
            },
            onDismiss = { archiveConfirmStudent = null },
        )
    }

    promoteTargets?.let { targets ->
        PromoteStudentsDialog(
            students = targets,
            directory = directory,
            isSubmitting = directory.isSubmitting,
            onConfirmPromote = { targetYearId, targetClassId, targetSectionId ->
                viewModel.promoteStudents(
                    session = session,
                    students = targets,
                    targetAcademicYearId = targetYearId,
                    targetClassId = targetClassId,
                    targetSectionId = targetSectionId,
                ) {
                    promoteTargets = null
                    selectedIds = emptySet()
                }
            },
            onDismiss = { promoteTargets = null },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Students & Admissions",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${filtered.size} record(s) matching filter",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(
                    onClick = {
                        editingDraft = StudentDraft(
                            admissionNumber = viewModel.nextAdmissionNumber(),
                        )
                    },
                    modifier = Modifier.testTag("new_admission_button"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Admit")
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    currentPage = 0
                },
                label = { Text("Search name, admission no, or mobile") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("student_search_input"),
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = !showArchived,
                        onClick = { showArchived = false; currentPage = 0 },
                        label = { Text("Active") },
                    )
                }
                item {
                    FilterChip(
                        selected = showArchived,
                        onClick = { showArchived = true; currentPage = 0 },
                        label = { Text("Transferred & Archived") },
                    )
                }
                item {
                    FilterChip(
                        selected = selectedClassId == null,
                        onClick = { selectedClassId = null; currentPage = 0 },
                        label = { Text("All Classes") },
                    )
                }
                items(directory.classes, key = { it.id }) { cls ->
                    FilterChip(
                        selected = selectedClassId == cls.id,
                        onClick = {
                            selectedClassId = if (selectedClassId == cls.id) null else cls.id
                            currentPage = 0
                        },
                        label = { Text(cls.name) },
                    )
                }
            }
        }

        if (selectedIds.isNotEmpty() && !showArchived) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${selectedIds.size} selected",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Button(
                            onClick = {
                                promoteTargets = directory.students.filter { it.id in selectedIds }
                            },
                        ) {
                            Icon(Icons.Filled.Upgrade, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Promote Selected")
                        }
                    }
                }
            }
        }

        if (pagedStudents.isEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text(
                        text = "No student records match your current search/filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        } else {
            items(pagedStudents, key = { it.id }) { stu ->
                val isSelected = stu.id in selectedIds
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
                        .testTag("student_card_${stu.admissionNumber}"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!showArchived) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { checked ->
                                    selectedIds = if (checked) selectedIds + stu.id else selectedIds - stu.id
                                },
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (!stu.photoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = stu.photoUrl,
                                    contentDescription = stu.fullName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.matchParentSize(),
                                )
                            } else {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stu.fullName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "${stu.admissionNumber} • ${stu.academicYearName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (stu.parentName.isNotBlank()) {
                                Text(
                                    text = "Parent: ${stu.parentName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        val (chipBg, chipFg) = when (stu.status) {
                            StudentStatus.ACTIVE -> EmeraldContainer to EmeraldSuccess
                            StudentStatus.TRANSFERRED -> CrimsonContainer to CrimsonError
                            StudentStatus.ARCHIVED -> AmberContainer to AmberWarning
                        }
                        Surface(
                            color = chipBg,
                            shape = MaterialTheme.shapes.extraSmall,
                        ) {
                            Text(
                                text = if (stu.status == StudentStatus.TRANSFERRED) "TC • ${stu.className}" else "${stu.className}-${stu.sectionName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = chipFg,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        if (filtered.size > pageSize) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = { if (safePage > 0) currentPage = safePage - 1 },
                        enabled = safePage > 0,
                    ) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous page")
                        Text("Prev")
                    }
                    Text(
                        text = "Page ${safePage + 1} of $totalPages",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    OutlinedButton(
                        onClick = { if (safePage < totalPages - 1) currentPage = safePage + 1 },
                        enabled = safePage < totalPages - 1,
                    ) {
                        Text("Next")
                        Icon(Icons.Filled.ChevronRight, contentDescription = "Next page")
                    }
                }
            }
        }
    }
}
