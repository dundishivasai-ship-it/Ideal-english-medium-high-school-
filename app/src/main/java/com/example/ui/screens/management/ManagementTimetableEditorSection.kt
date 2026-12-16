package com.example.ui.screens.management

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.model.ManagementDirectoryState
import com.example.domain.model.TimetableSlotItem
import com.example.domain.model.UserSession
import com.example.ui.components.ErpDropdownSelector
import com.example.ui.viewmodel.AdminReportsViewModel

@Composable
fun TimetableSlotCard(
    slot: TimetableSlotItem,
    onDelete: () -> Unit,
) {
    val dayName = when (slot.dayOfWeek) {
        1 -> "Mon"
        2 -> "Tue"
        3 -> "Wed"
        4 -> "Thu"
        5 -> "Fri"
        else -> "Sat"
    }
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$dayName • Period ${slot.periodNumber} • Class ${slot.className}-${slot.sectionName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${slot.subjectName} • ${slot.teacherName} (${slot.startTime}–${slot.endTime})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove Slot", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
fun AddTimetableSlotDialog(
    session: UserSession,
    directory: ManagementDirectoryState,
    adminViewModel: AdminReportsViewModel,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
) {
    val activeAyId = directory.academicYears.firstOrNull { it.isActive }?.id ?: directory.academicYears.firstOrNull()?.id.orEmpty()
    var classId by remember { mutableStateOf(directory.classes.firstOrNull()?.id.orEmpty()) }
    val matchingSections = remember(classId, directory.sections) {
        directory.sections.filter { it.classId == classId }
    }
    var sectionId by remember(classId) { mutableStateOf(matchingSections.firstOrNull()?.id.orEmpty()) }
    var subjectId by remember { mutableStateOf(directory.subjects.firstOrNull()?.id.orEmpty()) }
    var teacherId by remember { mutableStateOf(directory.teachers.firstOrNull()?.id.orEmpty()) }
    var dayOfWeek by remember { mutableIntStateOf(1) }
    var periodNumber by remember { mutableStateOf("1") }
    var startTime by remember { mutableStateOf("09:00") }
    var endTime by remember { mutableStateOf("09:45") }

    val days = listOf(1 to "Monday", 2 to "Tuesday", 3 to "Wednesday", 4 to "Thursday", 5 to "Friday", 6 to "Saturday")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Schedule Timetable Period") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ErpDropdownSelector(label = "Class", items = directory.classes, selectedItem = directory.classes.firstOrNull { it.id == classId }, itemLabel = { it.name }, onItemSelected = { classId = it.id })
                ErpDropdownSelector(label = "Section", items = matchingSections, selectedItem = matchingSections.firstOrNull { it.id == sectionId }, itemLabel = { it.name }, onItemSelected = { sectionId = it.id })
                ErpDropdownSelector(label = "Subject", items = directory.subjects, selectedItem = directory.subjects.firstOrNull { it.id == subjectId }, itemLabel = { it.name }, onItemSelected = { subjectId = it.id })
                ErpDropdownSelector(label = "Teacher", items = directory.teachers, selectedItem = directory.teachers.firstOrNull { it.id == teacherId }, itemLabel = { it.fullName }, onItemSelected = { teacherId = it.id })
                ErpDropdownSelector(label = "Day", items = days, selectedItem = days.first { it.first == dayOfWeek }, itemLabel = { it.second }, onItemSelected = { dayOfWeek = it.first })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = periodNumber,
                        onValueChange = { periodNumber = it },
                        label = { Text("Period #") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("Start (HH:MM)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text("End (HH:MM)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cls = directory.classes.firstOrNull { it.id == classId } ?: return@Button
                    val sec = matchingSections.firstOrNull { it.id == sectionId } ?: return@Button
                    val sub = directory.subjects.firstOrNull { it.id == subjectId } ?: return@Button
                    val tch = directory.teachers.firstOrNull { it.id == teacherId } ?: return@Button
                    adminViewModel.addTimetableSlot(
                        session = session,
                        academicYearId = activeAyId,
                        classId = cls.id,
                        className = cls.name,
                        sectionId = sec.id,
                        sectionName = sec.name,
                        subjectId = sub.id,
                        subjectName = sub.name,
                        teacherId = tch.id,
                        teacherName = tch.fullName,
                        dayOfWeek = dayOfWeek,
                        periodText = periodNumber,
                        startTime = startTime,
                        endTime = endTime,
                        onSuccess = onDismiss,
                    )
                },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("save_timetable_slot_button"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Schedule")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
