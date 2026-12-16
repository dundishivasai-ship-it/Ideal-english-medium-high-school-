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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.ManagementDirectoryState
import com.example.domain.model.TeacherAccountStatus
import com.example.domain.model.TeacherAssignmentRecord
import com.example.domain.model.TeacherDraft
import com.example.domain.model.TeacherRecord
import com.example.domain.model.UserSession
import com.example.ui.components.ActionConfirmationDialog
import com.example.ui.components.ErpDropdownSelector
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManagementTeachersScreen(
    session: UserSession,
    directory: ManagementDirectoryState,
    viewModel: ManagementDirectoryViewModel,
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<TeacherAccountStatus?>(null) }
    var editingDraft by remember { mutableStateOf<TeacherDraft?>(null) }
    var assignForTeacher by remember { mutableStateOf<TeacherRecord?>(null) }
    var removeAssignmentTarget by remember { mutableStateOf<TeacherAssignmentRecord?>(null) }

    val filtered = remember(directory.teachers, searchQuery, statusFilter) {
        directory.teachers.filter { t ->
            val matchesStatus = statusFilter == null || t.accountStatus == statusFilter
            val matchesQuery = searchQuery.isBlank() ||
                t.fullName.contains(searchQuery, ignoreCase = true) ||
                t.teacherCode.contains(searchQuery, ignoreCase = true) ||
                t.email.contains(searchQuery, ignoreCase = true)
            matchesStatus && matchesQuery
        }
    }

    editingDraft?.let { draft ->
        TeacherEditorDialog(
            initialDraft = draft,
            isSubmitting = directory.isSubmitting,
            onSave = { updated -> viewModel.saveTeacher(session, updated) { editingDraft = null } },
            onDismiss = { editingDraft = null },
        )
    }

    assignForTeacher?.let { teacher ->
        AssignTeacherClassDialog(
            teacher = teacher,
            directory = directory,
            isSubmitting = directory.isSubmitting,
            onConfirm = { ayId, clsId, secId, subId, isClassTeacher ->
                viewModel.assignTeacher(session, teacher.id, ayId, clsId, secId, subId, isClassTeacher) {
                    assignForTeacher = null
                }
            },
            onDismiss = { assignForTeacher = null },
        )
    }

    removeAssignmentTarget?.let { target ->
        ActionConfirmationDialog(
            title = "Remove Class Assignment?",
            message = "Remove ${target.className}-${target.sectionName} (${target.subjectName}) from this teacher?",
            confirmLabel = "Remove",
            isDestructive = true,
            onConfirm = {
                removeAssignmentTarget = null
                viewModel.removeTeacherAssignment(session, target.id)
            },
            onDismiss = { removeAssignmentTarget = null },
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
                        text = "Teacher Management",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "${filtered.size} staff record(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(
                    onClick = {
                        val nextSeq = directory.teachers.size + 1
                        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        editingDraft = TeacherDraft(
                            teacherCode = "TCH-${String.format(Locale.US, "%03d", nextSeq)}",
                            joiningDate = today,
                        )
                    },
                    modifier = Modifier.testTag("add_teacher_button"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Teacher")
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search teacher name, ID, or email") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("teacher_search_input"),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { statusFilter = null },
                    label = { Text("All") },
                )
                TeacherAccountStatus.entries.forEach { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = if (statusFilter == st) null else st },
                        label = { Text(st.label) },
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { teacher ->
            val (badgeBg, badgeFg) = when (teacher.accountStatus) {
                TeacherAccountStatus.ACTIVE -> EmeraldContainer to EmeraldSuccess
                TeacherAccountStatus.ON_LEAVE -> AmberContainer to AmberWarning
                TeacherAccountStatus.INACTIVE -> CrimsonContainer to CrimsonError
            }
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = teacher.fullName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "${teacher.teacherCode} • ${teacher.qualification.ifBlank { "Faculty" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(color = badgeBg, shape = MaterialTheme.shapes.extraSmall) {
                            Text(
                                text = teacher.accountStatus.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeFg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${teacher.email} • ${teacher.contactNumber}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Joined: ${teacher.joiningDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    if (teacher.assignments.isEmpty()) {
                        Text(
                            text = "No classes assigned yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            teacher.assignments.forEach { a ->
                                InputChip(
                                    selected = a.isClassTeacher,
                                    onClick = {},
                                    label = {
                                        val ctTag = if (a.isClassTeacher) " (CT)" else ""
                                        Text("${a.className}-${a.sectionName} ${a.subjectName}$ctTag")
                                    },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { removeAssignmentTarget = a },
                                            modifier = Modifier.size(18.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "Remove assignment",
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                editingDraft = TeacherDraft(
                                    id = teacher.id,
                                    teacherCode = teacher.teacherCode,
                                    fullName = teacher.fullName,
                                    contactNumber = teacher.contactNumber,
                                    email = teacher.email,
                                    address = teacher.address,
                                    qualification = teacher.qualification,
                                    joiningDate = teacher.joiningDate,
                                    accountStatus = teacher.accountStatus,
                                )
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit")
                        }
                        Button(
                            onClick = { assignForTeacher = teacher },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Assign Class")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeacherEditorDialog(
    initialDraft: TeacherDraft,
    isSubmitting: Boolean,
    onSave: (TeacherDraft) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember(initialDraft) { mutableStateOf(initialDraft) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (draft.id == null) "Add Teacher Profile" else "Edit Teacher Profile",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = draft.teacherCode,
                    onValueChange = { draft = draft.copy(teacherCode = it) },
                    label = { Text("Teacher ID *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = draft.fullName,
                    onValueChange = { draft = draft.copy(fullName = it) },
                    label = { Text("Teacher Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("teacher_name_input"),
                )
                OutlinedTextField(
                    value = draft.contactNumber,
                    onValueChange = { draft = draft.copy(contactNumber = it) },
                    label = { Text("Contact Number *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = draft.email,
                    onValueChange = { draft = draft.copy(email = it) },
                    label = { Text("Email Address *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = draft.qualification,
                    onValueChange = { draft = draft.copy(qualification = it) },
                    label = { Text("Qualification") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = draft.address,
                    onValueChange = { draft = draft.copy(address = it) },
                    label = { Text("Address") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = draft.joiningDate,
                    onValueChange = { draft = draft.copy(joiningDate = it) },
                    label = { Text("Joining Date (YYYY-MM-DD) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Account Status", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TeacherAccountStatus.entries.forEach { st ->
                        FilterChip(
                            selected = draft.accountStatus == st,
                            onClick = { draft = draft.copy(accountStatus = st) },
                            label = { Text(st.label) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(draft) },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("save_teacher_button"),
            ) {
                Text(if (isSubmitting) "Saving..." else "Save Teacher")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun AssignTeacherClassDialog(
    teacher: TeacherRecord,
    directory: ManagementDirectoryState,
    isSubmitting: Boolean,
    onConfirm: (academicYearId: String, classId: String, sectionId: String, subjectId: String, isClassTeacher: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var ayId by remember {
        mutableStateOf(directory.academicYears.firstOrNull { it.isActive }?.id ?: directory.academicYears.firstOrNull()?.id.orEmpty())
    }
    var classId by remember { mutableStateOf(directory.classes.firstOrNull()?.id.orEmpty()) }
    val sections = remember(classId, directory.sections) {
        directory.sections.filter { it.classId == classId }
    }
    var sectionId by remember(classId) { mutableStateOf(sections.firstOrNull()?.id.orEmpty()) }
    var subjectId by remember { mutableStateOf(directory.subjects.firstOrNull()?.id.orEmpty()) }
    var isClassTeacher by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Assign Class to ${teacher.fullName}", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ErpDropdownSelector(
                    label = "Academic Year",
                    items = directory.academicYears,
                    selectedItem = directory.academicYears.firstOrNull { it.id == ayId },
                    itemLabel = { it.name },
                    onItemSelected = { ayId = it.id },
                )
                ErpDropdownSelector(
                    label = "Class",
                    items = directory.classes,
                    selectedItem = directory.classes.firstOrNull { it.id == classId },
                    itemLabel = { it.name },
                    onItemSelected = { cls ->
                        classId = cls.id
                        sectionId = directory.sections.firstOrNull { it.classId == cls.id }?.id.orEmpty()
                    },
                )
                ErpDropdownSelector(
                    label = "Section",
                    items = sections,
                    selectedItem = sections.firstOrNull { it.id == sectionId },
                    itemLabel = { "Section ${it.name}" },
                    onItemSelected = { sectionId = it.id },
                )
                ErpDropdownSelector(
                    label = "Subject",
                    items = directory.subjects,
                    selectedItem = directory.subjects.firstOrNull { it.id == subjectId },
                    itemLabel = { "${it.name} (${it.code})" },
                    onItemSelected = { subjectId = it.id },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Mark as Class Teacher", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isClassTeacher, onCheckedChange = { isClassTeacher = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(ayId, classId, sectionId, subjectId, isClassTeacher) },
                enabled = !isSubmitting,
            ) {
                Text("Assign")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
