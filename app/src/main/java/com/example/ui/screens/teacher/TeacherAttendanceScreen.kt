package com.example.ui.screens.teacher

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.StudentAttendanceStats
import com.example.domain.model.TeacherPortalState
import com.example.domain.model.UserSession
import com.example.ui.components.ErpDropdownSelector
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.TeacherPortalViewModel
import java.util.Locale

@Composable
fun TeacherAttendanceScreen(
    session: UserSession,
    portalState: TeacherPortalState,
    viewModel: TeacherPortalViewModel,
    modifier: Modifier = Modifier,
) {
    val distinctSectionAssignments = remember(portalState.assignments) {
        portalState.assignments.distinctBy { it.sectionId }
    }
    var selectedAssignmentId by remember(distinctSectionAssignments) {
        mutableStateOf(distinctSectionAssignments.firstOrNull()?.id.orEmpty())
    }
    val selectedAssignment = distinctSectionAssignments.firstOrNull { it.id == selectedAssignmentId }
        ?: distinctSectionAssignments.firstOrNull()

    var subTab by remember { mutableIntStateOf(0) }
    var dateInput by remember(portalState.attendanceDate) { mutableStateOf(portalState.attendanceDate) }
    var correctionDialogVisible by remember { mutableStateOf(false) }
    var correctionReason by remember { mutableStateOf("") }
    var viewingStudentStats by remember { mutableStateOf<StudentAttendanceStats?>(null) }

    if (correctionDialogVisible && selectedAssignment != null) {
        AlertDialog(
            onDismissRequest = { correctionDialogVisible = false },
            title = { Text("Attendance Correction Reason") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "One or more saved attendance entries were modified. Enter a reason to record in correction history.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = correctionReason,
                        onValueChange = { correctionReason = it },
                        label = { Text("Reason for correction *") },
                        modifier = Modifier.fillMaxWidth().testTag("correction_reason_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        correctionDialogVisible = false
                        viewModel.saveAttendance(session, selectedAssignment, correctionReason)
                        correctionReason = ""
                    },
                ) {
                    Text("Confirm & Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { correctionDialogVisible = false }) { Text("Cancel") }
            },
        )
    }

    viewingStudentStats?.let { stats ->
        AlertDialog(
            onDismissRequest = { viewingStudentStats = null },
            title = {
                Column {
                    Text(stats.studentName, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "${stats.admissionNumber} • Attendance ${String.format(Locale.US, "%.1f%%", stats.percentage)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (portalState.selectedStudentHistory.isEmpty()) {
                        Text("No attendance entries recorded yet.")
                    } else {
                        portalState.selectedStudentHistory.take(15).forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(item.date, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = item.status.label + if (item.correctionsCount > 0) " (${item.correctionsCount} edit)" else "",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewingStudentStats = null }) { Text("Close") }
            },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Daily Attendance", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = subTab == 0,
                    onClick = { subTab = 0 },
                    label = { Text("Mark / Edit") },
                )
                FilterChip(
                    selected = subTab == 1,
                    onClick = { subTab = 1 },
                    label = { Text("Student History & %") },
                )
            }
        }

        if (selectedAssignment == null) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text(
                        text = "No class/section assignments found for your teacher account.",
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
            return@LazyColumn
        }

        item {
            ErpDropdownSelector(
                label = "Assigned Class & Section",
                items = distinctSectionAssignments,
                selectedItem = selectedAssignment,
                itemLabel = { "Class ${it.className} • Section ${it.sectionName}" },
                onItemSelected = { chosen ->
                    selectedAssignmentId = chosen.id
                    viewModel.selectAttendanceSectionAndDate(session, chosen.sectionId, dateInput)
                },
            )
            if (subTab == 0) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = dateInput,
                        onValueChange = { dateInput = it },
                        label = { Text("Date (YYYY-MM-DD)") },
                        leadingIcon = { Icon(Icons.Filled.CalendarToday, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("attendance_date_input"),
                    )
                    Button(
                        onClick = {
                            viewModel.selectAttendanceSectionAndDate(session, selectedAssignment.sectionId, dateInput)
                        },
                    ) {
                        Text("Load")
                    }
                }
            }
        }

        if (subTab == 0) {
            if (portalState.attendanceRoster.isEmpty()) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Text(
                            text = "No active students enrolled in Class ${selectedAssignment.className}-${selectedAssignment.sectionName}.",
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                }
            } else {
                items(portalState.attendanceRoster, key = { it.studentId }) { item ->
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.studentName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(item.admissionNumber, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (item.savedStatus != null) {
                                    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.extraSmall) {
                                        Text(
                                            text = "Saved" + if (item.correctionHistory.isNotEmpty()) " • ${item.correctionHistory.size} edit" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                AttendanceStatus.entries.forEach { st ->
                                    val selected = item.status == st
                                    val (bg, fg) = when (st) {
                                        AttendanceStatus.PRESENT -> EmeraldContainer to EmeraldSuccess
                                        AttendanceStatus.ABSENT -> CrimsonContainer to CrimsonError
                                        AttendanceStatus.LATE -> AmberContainer to AmberWarning
                                        AttendanceStatus.LEAVE -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
                                    }
                                    FilterChip(
                                        selected = selected,
                                        onClick = { viewModel.updateRosterStatus(item.studentId, st) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = bg,
                                            selectedLabelColor = fg,
                                        ),
                                        leadingIcon = if (selected) {
                                            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                        } else null,
                                        label = { Text(st.label, style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = {
                            if (viewModel.hasAttendanceCorrections()) {
                                correctionDialogVisible = true
                            } else {
                                viewModel.saveAttendance(session, selectedAssignment, "")
                            }
                        },
                        enabled = !portalState.isSubmitting,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_attendance_button"),
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (portalState.isSubmitting) "Saving..." else "Save Attendance for ${portalState.attendanceDate}")
                    }
                }
            }
        } else {
            items(portalState.studentAttendanceStats, key = { it.studentId }) { stats ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable {
                            viewModel.loadStudentHistory(session, selectedAssignment.sectionId, stats.studentId)
                            viewingStudentStats = stats
                        },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stats.studentName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "${stats.admissionNumber} • ${stats.presentOrLateDays}/${stats.totalDays} days present",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = EmeraldContainer, shape = MaterialTheme.shapes.small) {
                                Text(
                                    text = String.format(Locale.US, "%.1f%%", stats.percentage),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EmeraldSuccess,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.Filled.History, contentDescription = "View history", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
