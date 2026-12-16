package com.example.ui.screens.teacher

import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.HomeworkDraft
import com.example.domain.model.HomeworkItem
import com.example.domain.model.TeacherPortalState
import com.example.domain.model.TeacherScopedAssignment
import com.example.domain.model.UserSession
import com.example.ui.components.ActionConfirmationDialog
import com.example.ui.components.ErpDropdownSelector
import com.example.ui.viewmodel.TeacherPortalViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TeacherHomeworkScreen(
    session: UserSession,
    portalState: TeacherPortalState,
    viewModel: TeacherPortalViewModel,
    modifier: Modifier = Modifier,
) {
    var selectedClassFilter by remember { mutableStateOf<String?>(null) }
    var editingDraft by remember { mutableStateOf<HomeworkDraft?>(null) }
    var deleteTarget by remember { mutableStateOf<HomeworkItem?>(null) }

    val filtered = remember(portalState.homeworkList, selectedClassFilter) {
        portalState.homeworkList.filter { hw ->
            selectedClassFilter == null || hw.sectionId == selectedClassFilter
        }
    }

    editingDraft?.let { draft ->
        HomeworkEditorDialog(
            initialDraft = draft,
            assignments = portalState.assignments,
            isSubmitting = portalState.isSubmitting,
            onSave = { updated -> viewModel.saveHomework(session, updated) { editingDraft = null } },
            onDismiss = { editingDraft = null },
        )
    }

    deleteTarget?.let { hw ->
        ActionConfirmationDialog(
            title = "Delete Homework?",
            message = "Delete '${hw.title}' for Class ${hw.className}-${hw.sectionName}?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                deleteTarget = null
                viewModel.deleteHomework(session, hw.id)
            },
            onDismiss = { deleteTarget = null },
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
                    Text("Homework Assignments", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "${filtered.size} assignment(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(
                    onClick = {
                        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        editingDraft = HomeworkDraft(
                            assignmentId = portalState.assignments.firstOrNull()?.id.orEmpty(),
                            dueDate = today,
                        )
                    },
                    enabled = portalState.assignments.isNotEmpty(),
                    modifier = Modifier.testTag("create_homework_button"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Create")
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedClassFilter == null,
                        onClick = { selectedClassFilter = null },
                        label = { Text("All Classes") },
                    )
                }
                items(portalState.assignments.distinctBy { it.sectionId }, key = { it.sectionId }) { a ->
                    FilterChip(
                        selected = selectedClassFilter == a.sectionId,
                        onClick = { selectedClassFilter = if (selectedClassFilter == a.sectionId) null else a.sectionId },
                        label = { Text("${a.className}-${a.sectionName}") },
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text(
                        text = "No homework published yet for this filter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { hw ->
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
                            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.extraSmall) {
                                Text(
                                    text = "${hw.className}-${hw.sectionName} • ${hw.subjectName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            Text(
                                text = "Due: ${hw.dueDate}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(hw.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(hw.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        if (!hw.attachmentUrl.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Attachment linked",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val matchingAssignment = portalState.assignments.firstOrNull {
                                        it.sectionId == hw.sectionId && it.subjectId == hw.subjectId
                                    } ?: portalState.assignments.firstOrNull()
                                    editingDraft = HomeworkDraft(
                                        id = hw.id,
                                        assignmentId = matchingAssignment?.id.orEmpty(),
                                        title = hw.title,
                                        description = hw.description,
                                        dueDate = hw.dueDate,
                                        attachmentUrl = hw.attachmentUrl,
                                    )
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Edit")
                            }
                            OutlinedButton(
                                onClick = { deleteTarget = hw },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Delete", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeworkEditorDialog(
    initialDraft: HomeworkDraft,
    assignments: List<TeacherScopedAssignment>,
    isSubmitting: Boolean,
    onSave: (HomeworkDraft) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember(initialDraft) { mutableStateOf(initialDraft) }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            draft = draft.copy(attachmentUrl = uri.toString())
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (draft.id == null) "Create Homework" else "Edit Homework") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ErpDropdownSelector(
                    label = "Class, Section & Subject *",
                    items = assignments,
                    selectedItem = assignments.firstOrNull { it.id == draft.assignmentId },
                    itemLabel = { "${it.className}-${it.sectionName} • ${it.subjectName}" },
                    onItemSelected = { draft = draft.copy(assignmentId = it.id) },
                )
                OutlinedTextField(
                    value = draft.title,
                    onValueChange = { draft = draft.copy(title = it) },
                    label = { Text("Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("homework_title_input"),
                )
                OutlinedTextField(
                    value = draft.description,
                    onValueChange = { draft = draft.copy(description = it) },
                    label = { Text("Instructions / Description *") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = draft.dueDate,
                    onValueChange = { draft = draft.copy(dueDate = it) },
                    label = { Text("Submission Date (YYYY-MM-DD) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(
                    onClick = { docPicker.launch(arrayOf("application/pdf", "image/*")) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (draft.attachmentUrl.isNullOrBlank()) "Attach Document (PDF / Image)" else "Attachment Selected")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(draft) },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("save_homework_button"),
            ) {
                Text(if (isSubmitting) "Publishing..." else "Save Homework")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
