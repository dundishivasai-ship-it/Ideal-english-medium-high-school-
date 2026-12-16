package com.example.ui.screens.teacher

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.sandbox.Phase3SandboxStore
import com.example.domain.model.TeacherPortalState
import com.example.domain.model.UserSession
import com.example.ui.components.ErpDropdownSelector
import com.example.ui.components.StatMetricCard
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.TeacherPortalViewModel
import java.util.Locale

@Composable
fun TeacherExamsMarksScreen(
    session: UserSession,
    portalState: TeacherPortalState,
    viewModel: TeacherPortalViewModel,
    modifier: Modifier = Modifier,
) {
    var selectedExamId by remember(portalState.examinations) {
        mutableStateOf(portalState.examinations.firstOrNull()?.id.orEmpty())
    }
    val subjectsForExam = remember(selectedExamId, portalState.examSubjects) {
        portalState.examSubjects.filter { it.examinationId == selectedExamId }
    }
    var selectedExamSubjectId by remember(subjectsForExam) {
        mutableStateOf(subjectsForExam.firstOrNull()?.id.orEmpty())
    }
    val activeExamSubject = subjectsForExam.firstOrNull { it.id == selectedExamSubjectId }
        ?: subjectsForExam.firstOrNull()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Examinations & Marks Entry", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (portalState.gradeBands.isEmpty()) {
                    "Grade scale is configurable by Management in School Settings (showing raw marks & %)."
                } else {
                    "Applying Management-configured grading scale (${portalState.gradeBands.size} bands)."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (portalState.examinations.isEmpty() || activeExamSubject == null) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text(
                        text = "No scheduled examinations found for your assigned classes yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }
            return@LazyColumn
        }

        item {
            ErpDropdownSelector(
                label = "Examination",
                items = portalState.examinations,
                selectedItem = portalState.examinations.firstOrNull { it.id == selectedExamId },
                itemLabel = { it.name },
                onItemSelected = { selectedExamId = it.id },
            )
            Spacer(modifier = Modifier.height(10.dp))
            ErpDropdownSelector(
                label = "Class & Subject",
                items = subjectsForExam,
                selectedItem = activeExamSubject,
                itemLabel = {
                    "Class ${it.className} • ${it.subjectName} (Max ${it.maxMarks.toInt()})"
                },
                onItemSelected = { chosen ->
                    selectedExamSubjectId = chosen.id
                    viewModel.selectExamSubject(session, chosen)
                },
            )
        }

        item {
            val summary = viewModel.performanceSummary(activeExamSubject, portalState.markEntries)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StatMetricCard(
                    title = "Class Average",
                    value = String.format(Locale.US, "%.1f%%", summary.averagePercentage),
                    subtitle = "${summary.enteredCount}/${summary.totalStudents} entered",
                    icon = Icons.Filled.Analytics,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                StatMetricCard(
                    title = "Highest / Pass",
                    value = "${summary.highestMarks.toInt()}/${activeExamSubject.maxMarks.toInt()}",
                    subtitle = "${summary.passedCount} passing • ${summary.absentCount} absent",
                    icon = Icons.Filled.Analytics,
                    accentColor = EmeraldSuccess,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        items(portalState.markEntries, key = { it.studentId }) { entry ->
            val numeric = entry.obtainedMarksText.toDoubleOrNull()
            val pct = if (!entry.isAbsent && numeric != null && activeExamSubject.maxMarks > 0) {
                (numeric * 100.0) / activeExamSubject.maxMarks
            } else null
            val computedGrade = Phase3SandboxStore.calculateGrade(pct, portalState.gradeBands)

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
                            Text(entry.studentName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(entry.admissionNumber, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (entry.isAbsent) {
                            Surface(color = AmberContainer, shape = MaterialTheme.shapes.extraSmall) {
                                Text(
                                    text = "ABSENT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberWarning,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        } else if (pct != null) {
                            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.extraSmall) {
                                val gradeText = computedGrade?.let { " • $it" }.orEmpty()
                                Text(
                                    text = String.format(Locale.US, "%.1f%%", pct) + gradeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = entry.obtainedMarksText,
                            onValueChange = { viewModel.updateMarkEntry(entry.studentId, it, entry.isAbsent, entry.remarks) },
                            label = { Text("Marks / ${activeExamSubject.maxMarks.toInt()}") },
                            enabled = !entry.isAbsent,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f).testTag("marks_input_${entry.admissionNumber}"),
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = entry.isAbsent,
                                onCheckedChange = { checked ->
                                    viewModel.updateMarkEntry(entry.studentId, entry.obtainedMarksText, checked, entry.remarks)
                                },
                            )
                            Text("Absent", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = { viewModel.saveMarks(session, activeExamSubject) },
                enabled = !portalState.isSubmitting,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_marks_button"),
            ) {
                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (portalState.isSubmitting) "Saving Marks..." else "Save Examination Marks")
            }
        }
    }
}
