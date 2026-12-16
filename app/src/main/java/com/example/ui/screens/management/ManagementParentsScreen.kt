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
import androidx.compose.material.icons.filled.Link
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
import com.example.domain.model.ParentChildLink
import com.example.domain.model.ParentDraft
import com.example.domain.model.ParentRecord
import com.example.domain.model.ParentRelationship
import com.example.domain.model.UserSession
import com.example.ui.components.ActionConfirmationDialog
import com.example.ui.components.ErpDropdownSelector
import com.example.ui.viewmodel.ManagementDirectoryViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManagementParentsScreen(
    session: UserSession,
    directory: ManagementDirectoryState,
    viewModel: ManagementDirectoryViewModel,
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }
    var editingDraft by remember { mutableStateOf<ParentDraft?>(null) }
    var linkingParent by remember { mutableStateOf<ParentRecord?>(null) }
    var unlinkTarget by remember { mutableStateOf<ParentChildLink?>(null) }

    val filtered = remember(directory.parents, searchQuery) {
        directory.parents.filter { p ->
            searchQuery.isBlank() ||
                p.fullName.contains(searchQuery, ignoreCase = true) ||
                p.mobileNumber.contains(searchQuery, ignoreCase = true) ||
                p.linkedStudents.any { it.studentName.contains(searchQuery, ignoreCase = true) }
        }
    }

    editingDraft?.let { draft ->
        ParentEditorDialog(
            initialDraft = draft,
            isSubmitting = directory.isSubmitting,
            onSave = { updated -> viewModel.saveParent(session, updated) { editingDraft = null } },
            onDismiss = { editingDraft = null },
        )
    }

    linkingParent?.let { parent ->
        LinkChildDialog(
            parent = parent,
            directory = directory,
            isSubmitting = directory.isSubmitting,
            onConfirm = { studentId, rel, isPrimary ->
                viewModel.linkParentStudent(session, parent.id, studentId, rel, isPrimary) {
                    linkingParent = null
                }
            },
            onDismiss = { linkingParent = null },
        )
    }

    unlinkTarget?.let { link ->
        ActionConfirmationDialog(
            title = "Unlink Student?",
            message = "Remove parent access to ${link.studentName} (${link.admissionNumber})?",
            confirmLabel = "Unlink",
            isDestructive = true,
            onConfirm = {
                unlinkTarget = null
                viewModel.unlinkParentStudent(session, link.linkId)
            },
            onDismiss = { unlinkTarget = null },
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
                    Text("Parent Management", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "${filtered.size} parent/guardian record(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(
                    onClick = { editingDraft = ParentDraft() },
                    modifier = Modifier.testTag("add_parent_button"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Parent")
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search parent name, mobile, or linked student") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("parent_search_input"),
            )
        }

        items(filtered, key = { it.id }) { parent ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(
                        text = parent.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Mobile: ${parent.mobileNumber}" +
                            if (parent.email.isNotBlank()) " • ${parent.email}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (parent.address.isNotBlank()) {
                        Text(
                            text = parent.address,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    if (parent.linkedStudents.isEmpty()) {
                        Text(
                            text = "No students linked yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            parent.linkedStudents.forEach { link ->
                                InputChip(
                                    selected = link.isPrimary,
                                    onClick = {},
                                    label = {
                                        Text("${link.studentName} (${link.className}-${link.sectionName})")
                                    },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { unlinkTarget = link },
                                            modifier = Modifier.size(18.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "Unlink student",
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
                                editingDraft = ParentDraft(
                                    id = parent.id,
                                    fullName = parent.fullName,
                                    mobileNumber = parent.mobileNumber,
                                    email = parent.email,
                                    address = parent.address,
                                    emergencyContact = parent.emergencyContact,
                                )
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit")
                        }
                        Button(
                            onClick = { linkingParent = parent },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Link Child")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParentEditorDialog(
    initialDraft: ParentDraft,
    isSubmitting: Boolean,
    onSave: (ParentDraft) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember(initialDraft) { mutableStateOf(initialDraft) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (draft.id == null) "Add Parent / Guardian" else "Edit Parent / Guardian",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = draft.fullName,
                    onValueChange = { draft = draft.copy(fullName = it) },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("parent_name_input"),
                )
                OutlinedTextField(
                    value = draft.mobileNumber,
                    onValueChange = { draft = draft.copy(mobileNumber = it) },
                    label = { Text("Mobile Number *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = draft.email,
                    onValueChange = { draft = draft.copy(email = it) },
                    label = { Text("Email") },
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
                    value = draft.emergencyContact,
                    onValueChange = { draft = draft.copy(emergencyContact = it) },
                    label = { Text("Emergency Contact") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(draft) },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("save_parent_button"),
            ) {
                Text(if (isSubmitting) "Saving..." else "Save Parent")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun LinkChildDialog(
    parent: ParentRecord,
    directory: ManagementDirectoryState,
    isSubmitting: Boolean,
    onConfirm: (studentId: String, relationship: ParentRelationship, isPrimary: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val activeStudents = remember(directory.students) { directory.students.filter { !it.isArchived } }
    var selectedStudentId by remember { mutableStateOf(activeStudents.firstOrNull()?.id.orEmpty()) }
    var relationship by remember { mutableStateOf(ParentRelationship.GUARDIAN) }
    var isPrimary by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Link Student to ${parent.fullName}", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ErpDropdownSelector(
                    label = "Select Student",
                    items = activeStudents,
                    selectedItem = activeStudents.firstOrNull { it.id == selectedStudentId },
                    itemLabel = { "${it.fullName} (${it.admissionNumber})" },
                    onItemSelected = { selectedStudentId = it.id },
                )
                Text("Relationship", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ParentRelationship.entries.forEach { rel ->
                        FilterChip(
                            selected = relationship == rel,
                            onClick = { relationship = rel },
                            label = { Text(rel.label) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Primary Guardian", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isPrimary, onCheckedChange = { isPrimary = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedStudentId, relationship, isPrimary) },
                enabled = !isSubmitting,
            ) {
                Text("Link Student")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
