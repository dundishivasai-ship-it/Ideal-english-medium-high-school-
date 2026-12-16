package com.example.ui.screens.parent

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.pdf.ReportCardPdfGenerator
import com.example.domain.model.ParentChildProfile
import com.example.domain.model.ParentPortalState
import com.example.domain.model.UserSession
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.ParentPortalViewModel
import java.util.Locale

@Composable
fun ParentChildSelectorRow(
    session: UserSession,
    children: List<ParentChildProfile>,
    selectedChildId: String,
    viewModel: ParentPortalViewModel,
) {
    if (children.isEmpty()) return
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(children, key = { it.studentId }) { child ->
            FilterChip(
                selected = child.studentId == selectedChildId,
                onClick = { viewModel.selectChild(session, child) },
                label = { Text("${child.fullName} (${child.className}-${child.sectionName})") },
                modifier = Modifier.testTag("parent_child_chip_${child.admissionNumber}"),
            )
        }
    }
}

@Composable
fun ParentResultsScreen(
    session: UserSession,
    portalState: ParentPortalState,
    viewModel: ParentPortalViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val child = portalState.selectedChild

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Examination Marks & Report Cards", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
            ParentChildSelectorRow(session, portalState.children, portalState.selectedChildId, viewModel)
        }

        if (child == null) {
            item {
                ParentEmptyCard("No student records are linked to your parent account.")
            }
            return@LazyColumn
        }

        if (portalState.examResults.isEmpty()) {
            item {
                ParentEmptyCard("No examination marks published for ${child.fullName} yet.")
            }
        } else {
            items(portalState.examResults, key = { it.examinationId }) { result ->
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
                                Text(result.examinationName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(result.examDatesLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Surface(
                                color = if (result.isResultApproved) EmeraldContainer else AmberContainer,
                                shape = MaterialTheme.shapes.extraSmall,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (result.isResultApproved) {
                                        Icon(Icons.Filled.Verified, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = if (result.isResultApproved) "APPROVED" else "PENDING",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (result.isResultApproved) EmeraldSuccess else AmberWarning,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        result.subjectMarks.forEach { mark ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(mark.subjectName, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                val scoreStr = when {
                                    mark.isAbsent -> "AB"
                                    mark.obtainedMarks != null -> "${mark.obtainedMarks.toInt()} / ${mark.maxMarks.toInt()}"
                                    else -> "-- / ${mark.maxMarks.toInt()}"
                                }
                                Text(
                                    text = scoreStr + (mark.grade?.let { " ($it)" }.orEmpty()),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Total: ${result.totalObtained.toInt()} / ${result.totalMax.toInt()}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Overall: ${String.format(Locale.US, "%.1f%%", result.overallPercentage)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { ReportCardPdfGenerator.printReportCard(context, child, result) },
                            enabled = result.isResultApproved,
                            modifier = Modifier.fillMaxWidth().testTag("print_report_card_button"),
                        ) {
                            Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (result.isResultApproved) "Print / Save A4 Report Card"
                                else "Report Card Awaiting Approval"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ParentEmptyCard(message: String) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(20.dp),
        )
    }
}
