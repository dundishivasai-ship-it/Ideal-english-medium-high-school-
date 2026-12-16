package com.example.ui.screens.management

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AcademicYearItem
import com.example.domain.model.ManagementDirectoryState
import com.example.domain.model.UserSession
import com.example.ui.components.ActionConfirmationDialog
import com.example.ui.components.EmptyManagementCard
import com.example.ui.components.ErpDropdownSelector
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.ManagementDirectoryViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManagementAcademicsScreen(
    session: UserSession,
    directory: ManagementDirectoryState,
    viewModel: ManagementDirectoryViewModel,
    adminState: com.example.domain.model.AdminReportsState? = null,
    adminViewModel: com.example.ui.viewmodel.AdminReportsViewModel? = null,
    modifier: Modifier = Modifier,
) {
    var subTab by remember { mutableIntStateOf(0) }
    var showAddClassDialog by remember { mutableStateOf(false) }
    var showAddSectionDialog by remember { mutableStateOf(false) }
    var showAddSubjectDialog by remember { mutableStateOf(false) }
    var showAddYearDialog by remember { mutableStateOf(false) }
    var showAddTimetableDialog by remember { mutableStateOf(false) }
    var activateYearTarget by remember { mutableStateOf<AcademicYearItem?>(null) }

    if (showAddTimetableDialog && adminViewModel != null) {
        AddTimetableSlotDialog(
            session = session,
            directory = directory,
            adminViewModel = adminViewModel,
            isSubmitting = adminState?.isSubmitting == true,
            onDismiss = { showAddTimetableDialog = false },
        )
    }

    if (showAddClassDialog) {
        AddClassDialog(
            nextOrder = (directory.classes.maxOfOrNull { it.displayOrder } ?: -1) + 1,
            isSubmitting = directory.isSubmitting,
            onSave = { name, order ->
                viewModel.createClass(session, name, order) { showAddClassDialog = false }
            },
            onDismiss = { showAddClassDialog = false },
        )
    }

    if (showAddSectionDialog) {
        AddSectionDialog(
            directory = directory,
            isSubmitting = directory.isSubmitting,
            onSave = { classId, name, cap ->
                viewModel.createSection(session, classId, name, cap) { showAddSectionDialog = false }
            },
            onDismiss = { showAddSectionDialog = false },
        )
    }

    if (showAddSubjectDialog) {
        AddSubjectDialog(
            isSubmitting = directory.isSubmitting,
            onSave = { code, name, desc ->
                viewModel.createSubject(session, code, name, desc) { showAddSubjectDialog = false }
            },
            onDismiss = { showAddSubjectDialog = false },
        )
    }

    if (showAddYearDialog) {
        AddAcademicYearDialog(
            isSubmitting = directory.isSubmitting,
            onSave = { name, start, end, active ->
                viewModel.createAcademicYear(session, name, start, end, active) { showAddYearDialog = false }
            },
            onDismiss = { showAddYearDialog = false },
        )
    }

    activateYearTarget?.let { year ->
        ActionConfirmationDialog(
            title = "Set Active Academic Year?",
            message = "Switch the school's active academic year to ${year.name}? New admissions and default views will use this year.",
            confirmLabel = "Activate",
            onConfirm = {
                activateYearTarget = null
                viewModel.activateAcademicYear(session, year.id)
            },
            onDismiss = { activateYearTarget = null },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Academics & Configuration", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = subTab == 0,
                        onClick = { subTab = 0 },
                        label = { Text("Classes & Sections") },
                    )
                }
                item {
                    FilterChip(
                        selected = subTab == 1,
                        onClick = { subTab = 1 },
                        label = { Text("Subjects") },
                    )
                }
                item {
                    FilterChip(
                        selected = subTab == 2,
                        onClick = { subTab = 2 },
                        label = { Text("Academic Years") },
                    )
                }
                if (adminViewModel != null) {
                    item {
                        FilterChip(
                            selected = subTab == 3,
                            onClick = { subTab = 3 },
                            label = { Text("Timetable") },
                            modifier = Modifier.testTag("academics_tab_timetable"),
                        )
                    }
                }
            }
        }

        when (subTab) {
            0 -> {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showAddClassDialog = true },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Class")
                        }
                        Button(
                            onClick = { showAddSectionDialog = true },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Section")
                        }
                    }
                }
                items(directory.classes, key = { it.id }) { cls ->
                    val clsSections = directory.sections.filter { it.classId == cls.id }
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = cls.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "${clsSections.size} Section(s)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (clsSections.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    clsSections.forEach { sec ->
                                        AssistChip(
                                            onClick = {},
                                            label = {
                                                val cap = sec.capacity?.let { " (Cap $it)" }.orEmpty()
                                                Text("Sec ${sec.name}$cap")
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    Button(
                        onClick = { showAddSubjectDialog = true },
                        modifier = Modifier.testTag("add_subject_button"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Subject")
                    }
                }
                items(directory.subjects, key = { it.id }) { sub ->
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
                                Text(sub.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                if (sub.description.isNotBlank()) {
                                    Text(sub.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = MaterialTheme.shapes.extraSmall,
                            ) {
                                Text(
                                    text = sub.code,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            2 -> {
                item {
                    Button(
                        onClick = { showAddYearDialog = true },
                        modifier = Modifier.testTag("add_academic_year_button"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Academic Year")
                    }
                }
                items(directory.academicYears, key = { it.id }) { year ->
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
                                Text(year.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "${year.startDate} to ${year.endDate}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (year.isActive) {
                                Surface(color = EmeraldContainer, shape = MaterialTheme.shapes.extraSmall) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                                    }
                                }
                            } else {
                                OutlinedButton(onClick = { activateYearTarget = year }) {
                                    Text("Set Active")
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                item {
                    Button(
                        onClick = { showAddTimetableDialog = true },
                        modifier = Modifier.testTag("add_timetable_slot_button"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Schedule Period")
                    }
                }
                val slots = adminState?.timetables.orEmpty()
                if (slots.isEmpty()) {
                    item { EmptyManagementCard("No timetable slots scheduled yet.") }
                } else {
                    items(slots, key = { it.id }) { slot ->
                        TimetableSlotCard(
                            slot = slot,
                            onDelete = { adminViewModel?.deleteTimetableSlot(session, slot.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddClassDialog(
    nextOrder: Int,
    isSubmitting: Boolean,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var order by remember { mutableStateOf(nextOrder.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Class") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Class Name (e.g., 1st, LKG)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = order,
                    onValueChange = { order = it },
                    label = { Text("Display Order (0, 1, 2...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, order) }, enabled = !isSubmitting) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun AddSectionDialog(
    directory: ManagementDirectoryState,
    isSubmitting: Boolean,
    onSave: (classId: String, name: String, capacity: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var classId by remember { mutableStateOf(directory.classes.firstOrNull()?.id.orEmpty()) }
    var name by remember { mutableStateOf("") }
    var capacity by remember { mutableStateOf("40") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Section") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ErpDropdownSelector(
                    label = "Class",
                    items = directory.classes,
                    selectedItem = directory.classes.firstOrNull { it.id == classId },
                    itemLabel = { it.name },
                    onItemSelected = { classId = it.id },
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Section Name (e.g., A, B, C)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = capacity,
                    onValueChange = { capacity = it },
                    label = { Text("Seat Capacity") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(classId, name, capacity) }, enabled = !isSubmitting) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun AddSubjectDialog(
    isSubmitting: Boolean,
    onSave: (code: String, name: String, description: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Subject") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Subject Code (e.g., BIO)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Subject Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(code, name, description) }, enabled = !isSubmitting) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun AddAcademicYearDialog(
    isSubmitting: Boolean,
    onSave: (name: String, start: String, end: String, activateNow: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var startDate by remember { mutableStateOf("") }
    var endDate by remember { mutableStateOf("") }
    var activateNow by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configure Academic Year") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Academic Year Label (e.g., 2027-2028) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = startDate,
                    onValueChange = { startDate = it },
                    label = { Text("Start Date (YYYY-MM-DD) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = endDate,
                    onValueChange = { endDate = it },
                    label = { Text("End Date (YYYY-MM-DD) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Set as Active Year", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = activateNow, onCheckedChange = { activateNow = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, startDate, endDate, activateNow) }, enabled = !isSubmitting) {
                Text("Save Year")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
