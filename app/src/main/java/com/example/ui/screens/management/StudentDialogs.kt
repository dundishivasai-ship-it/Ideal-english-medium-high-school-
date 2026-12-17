package com.example.ui.screens.management

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Upgrade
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.AcademicYearItem
import com.example.domain.model.GenderOption
import com.example.domain.model.ManagementDirectoryState
import com.example.domain.model.StudentAcademicHistoryItem
import com.example.domain.model.StudentDraft
import com.example.domain.model.StudentHistoricalSnapshot
import com.example.domain.model.StudentRecord
import com.example.domain.model.StudentStatus
import com.example.ui.components.ErpDropdownSelector
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StudentAdmissionDialog(
    initialDraft: StudentDraft,
    directory: ManagementDirectoryState,
    isSubmitting: Boolean,
    onSave: (StudentDraft) -> Unit,
    onDismiss: () -> Unit,
) {
    val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var draft by remember(initialDraft) {
        mutableStateOf(
            initialDraft.copy(
                admissionDate = initialDraft.admissionDate.ifBlank { todayIso },
                academicYearId = initialDraft.academicYearId.ifBlank {
                    directory.academicYears.firstOrNull { it.isActive }?.id
                        ?: directory.academicYears.firstOrNull()?.id.orEmpty()
                },
                classId = initialDraft.classId.ifBlank { directory.classes.firstOrNull()?.id.orEmpty() },
            )
        )
    }

    val sectionsForClass = remember(draft.classId, directory.sections) {
        directory.sections.filter { it.classId == draft.classId }
    }
    if (draft.sectionId.isBlank() && sectionsForClass.isNotEmpty()) {
        draft = draft.copy(sectionId = sectionsForClass.first().id)
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            draft = draft.copy(photoUrl = uri.toString())
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (draft.id == null) "New Student Admission" else "Edit Student Record",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (!draft.photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = draft.photoUrl,
                                contentDescription = "Student Photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize(),
                            )
                        } else {
                            Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    ) {
                        Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (draft.photoUrl == null) "Select Photo" else "Change Photo")
                    }
                }

                OutlinedTextField(
                    value = draft.admissionNumber,
                    onValueChange = { draft = draft.copy(admissionNumber = it) },
                    label = { Text("Admission Number *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("student_admission_no_input"),
                )
                OutlinedTextField(
                    value = draft.fullName,
                    onValueChange = { draft = draft.copy(fullName = it) },
                    label = { Text("Student Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("student_name_input"),
                )
                OutlinedTextField(
                    value = draft.dateOfBirth,
                    onValueChange = { draft = draft.copy(dateOfBirth = it) },
                    label = { Text("Date of Birth (YYYY-MM-DD) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("Gender *", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GenderOption.entries.forEach { option ->
                        FilterChip(
                            selected = draft.gender == option,
                            onClick = { draft = draft.copy(gender = option) },
                            label = { Text(option.label) },
                        )
                    }
                }

                ErpDropdownSelector(
                    label = "Academic Year *",
                    items = directory.academicYears,
                    selectedItem = directory.academicYears.firstOrNull { it.id == draft.academicYearId },
                    itemLabel = { it.name },
                    onItemSelected = { draft = draft.copy(academicYearId = it.id) },
                )

                ErpDropdownSelector(
                    label = "Class *",
                    items = directory.classes,
                    selectedItem = directory.classes.firstOrNull { it.id == draft.classId },
                    itemLabel = { it.name },
                    onItemSelected = { cls ->
                        val nextSec = directory.sections.firstOrNull { it.classId == cls.id }?.id.orEmpty()
                        draft = draft.copy(classId = cls.id, sectionId = nextSec)
                    },
                )

                ErpDropdownSelector(
                    label = "Section *",
                    items = sectionsForClass,
                    selectedItem = sectionsForClass.firstOrNull { it.id == draft.sectionId },
                    itemLabel = { "Section ${it.name}" },
                    onItemSelected = { draft = draft.copy(sectionId = it.id) },
                )

                OutlinedTextField(
                    value = draft.admissionDate,
                    onValueChange = { draft = draft.copy(admissionDate = it) },
                    label = { Text("Admission Date (YYYY-MM-DD) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = draft.parentName,
                    onValueChange = { draft = draft.copy(parentName = it) },
                    label = { Text("Parent / Guardian Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = draft.parentMobile,
                    onValueChange = { draft = draft.copy(parentMobile = it) },
                    label = { Text("Parent Mobile Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = draft.address,
                    onValueChange = { draft = draft.copy(address = it) },
                    label = { Text("Residential Address *") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = draft.emergencyContact,
                    onValueChange = { draft = draft.copy(emergencyContact = it) },
                    label = { Text("Emergency Contact *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = draft.previousSchool,
                    onValueChange = { draft = draft.copy(previousSchool = it) },
                    label = { Text("Previous School") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(draft) },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("save_student_button"),
            ) {
                Text(if (isSubmitting) "Saving..." else "Save Student")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun StudentDetailDialog(
    student: StudentRecord,
    history: List<StudentAcademicHistoryItem>,
    historicalSnapshot: StudentHistoricalSnapshot? = null,
    onEdit: (() -> Unit)? = null,
    onToggleArchive: (() -> Unit)? = null,
    onPromote: (() -> Unit)? = null,
    onIssueTc: (() -> Unit)? = null,
    onPrintTc: (() -> Unit)? = null,
    onSaveTcPdf: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val (statusBg, statusFg) = when (student.status) {
        StudentStatus.ACTIVE -> EmeraldContainer to EmeraldSuccess
        StudentStatus.TRANSFERRED -> CrimsonContainer to CrimsonError
        StudentStatus.ARCHIVED -> AmberContainer to AmberWarning
    }
    val tc = historicalSnapshot?.transferCertificate ?: student.transferCertificate

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = student.fullName,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(color = statusBg, shape = MaterialTheme.shapes.extraSmall) {
                        Text(
                            text = student.status.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = statusFg,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                Text(
                    text = "${student.admissionNumber} • Class ${student.className}-${student.sectionName}",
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
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DetailRow("Academic Year", student.academicYearName)
                DetailRow("Date of Birth", student.dateOfBirth)
                DetailRow("Gender", student.gender.label)
                DetailRow("Admission Date", student.admissionDate)
                DetailRow("Parent / Guardian", student.parentName.ifBlank { "Not linked" })
                DetailRow("Parent Mobile", student.parentMobile.ifBlank { "-" })
                DetailRow("Emergency Contact", student.emergencyContact)
                DetailRow("Address", student.address)
                if (student.previousSchool.isNotBlank()) {
                    DetailRow("Previous School", student.previousSchool)
                }

                if (tc != null) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Card(
                        shape = MaterialTheme.shapes.small,
                        colors = CardDefaults.cardColors(containerColor = CrimsonContainer.copy(alpha = 0.55f)),
                        border = BorderStroke(1.dp, CrimsonError.copy(alpha = 0.4f)),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Description, contentDescription = null, tint = CrimsonError, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Transfer Certificate Issued", style = MaterialTheme.typography.titleSmall, color = CrimsonError)
                            }
                            DetailRow("TC Number", tc.tcNumber)
                            DetailRow("Issue Date", tc.issueDate)
                            DetailRow("Leaving Date", tc.leavingDate)
                            DetailRow("Reason", tc.reasonForLeaving)
                            DetailRow("Conduct", tc.conduct)
                            DetailRow("Principal", tc.principalNameSnapshot)
                            if (onPrintTc != null || onSaveTcPdf != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (onPrintTc != null) {
                                        Button(onClick = onPrintTc, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Print TC")
                                        }
                                    }
                                    if (onSaveTcPdf != null) {
                                        OutlinedButton(onClick = onSaveTcPdf, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Save PDF")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (historicalSnapshot != null) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("Preserved Historical Records", style = MaterialTheme.typography.titleSmall)
                    DetailRow(
                        "Attendance Preserved",
                        if (historicalSnapshot.totalAttendanceDays == 0) "No entries logged"
                        else "${historicalSnapshot.presentOrLateDays}/${historicalSnapshot.totalAttendanceDays} days (${String.format(Locale.US, "%.1f%%", historicalSnapshot.attendancePercentage)})"
                    )
                    historicalSnapshot.feeAccount?.let { fee ->
                        DetailRow("Total Fee / Paid", "₹${fee.netPayableInr.toInt()} / ₹${fee.paidInr.toInt()}")
                        DetailRow("Fee Balance", "₹${fee.pendingInr.toInt()}")
                    }
                    DetailRow("Payment Receipts", "${historicalSnapshot.payments.size} record(s)")
                    if (historicalSnapshot.examSummaries.isNotEmpty()) {
                        historicalSnapshot.examSummaries.forEach { summary ->
                            Text(
                                text = "• $summary",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Academic Year History", style = MaterialTheme.typography.titleSmall)
                }

                if (history.isEmpty()) {
                    Text(
                        text = "No historical academic year records yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    history.forEach { rec ->
                        Card(
                            shape = MaterialTheme.shapes.small,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "${rec.academicYearName} • ${rec.className}-${rec.sectionName}",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = MaterialTheme.shapes.extraSmall,
                                    ) {
                                        Text(
                                            text = rec.status.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                if (rec.remarks.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(rec.remarks, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                if (onEdit != null || onToggleArchive != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (onEdit != null) {
                            OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Edit")
                            }
                        }
                        if (onToggleArchive != null && student.status != StudentStatus.TRANSFERRED) {
                            OutlinedButton(onClick = onToggleArchive, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = if (student.isArchived) Icons.Filled.Restore else Icons.Filled.Archive,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (student.isArchived) "Restore" else "Archive")
                            }
                        }
                    }
                }
                if (student.isActiveEnrollment && onPromote != null) {
                    Button(
                        onClick = onPromote,
                        modifier = Modifier.fillMaxWidth().testTag("promote_student_button"),
                    ) {
                        Icon(Icons.Filled.Upgrade, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Promote to Next Academic Year")
                    }
                }
                if (student.isActiveEnrollment && onIssueTc != null) {
                    Button(
                        onClick = onIssueTc,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().testTag("profile_issue_tc_button"),
                    ) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Issue Transfer Certificate (TC)")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
fun PromoteStudentsDialog(
    students: List<StudentRecord>,
    directory: ManagementDirectoryState,
    isSubmitting: Boolean,
    onConfirmPromote: (targetAcademicYearId: String, targetClassId: String, targetSectionId: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val firstStudent = students.firstOrNull()
    val defaultNextClass = remember(firstStudent, directory.classes) {
        val currentOrder = directory.classes.firstOrNull { it.id == firstStudent?.classId }?.displayOrder ?: 0
        directory.classes.firstOrNull { it.displayOrder > currentOrder } ?: directory.classes.lastOrNull()
    }
    var targetYearId by remember {
        mutableStateOf(
            directory.academicYears.firstOrNull { it.id != firstStudent?.academicYearId }?.id
                ?: directory.academicYears.firstOrNull()?.id.orEmpty()
        )
    }
    var targetClassId by remember { mutableStateOf(defaultNextClass?.id.orEmpty()) }
    val sections = remember(targetClassId, directory.sections) {
        directory.sections.filter { it.classId == targetClassId }
    }
    var targetSectionId by remember(targetClassId) {
        mutableStateOf(sections.firstOrNull()?.id.orEmpty())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Promote ${students.size} Student(s)", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Prior academic year enrollments will be preserved as 'promoted' in student academic records.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ErpDropdownSelector(
                    label = "Target Academic Year",
                    items = directory.academicYears,
                    selectedItem = directory.academicYears.firstOrNull { it.id == targetYearId },
                    itemLabel = AcademicYearItem::name,
                    onItemSelected = { targetYearId = it.id },
                )
                ErpDropdownSelector(
                    label = "Target Class",
                    items = directory.classes,
                    selectedItem = directory.classes.firstOrNull { it.id == targetClassId },
                    itemLabel = { it.name },
                    onItemSelected = { cls ->
                        targetClassId = cls.id
                        targetSectionId = directory.sections.firstOrNull { it.classId == cls.id }?.id.orEmpty()
                    },
                )
                ErpDropdownSelector(
                    label = "Target Section",
                    items = sections,
                    selectedItem = sections.firstOrNull { it.id == targetSectionId },
                    itemLabel = { "Section ${it.name}" },
                    onItemSelected = { targetSectionId = it.id },
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmPromote(targetYearId, targetClassId, targetSectionId) },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("confirm_promote_button"),
            ) {
                Text(if (isSubmitting) "Promoting..." else "Confirm Promotion")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
