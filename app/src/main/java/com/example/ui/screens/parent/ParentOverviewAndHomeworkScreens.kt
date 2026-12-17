package com.example.ui.screens.parent

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.ParentPortalState
import com.example.domain.model.UserSession
import com.example.ui.components.StatMetricCard
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldAcademic
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.PureWhite
import com.example.ui.viewmodel.ParentPortalViewModel
import java.util.Locale

@Composable
fun ParentPortalOverviewScreen(
    session: UserSession,
    portalState: ParentPortalState,
    viewModel: ParentPortalViewModel,
    modifier: Modifier = Modifier,
) {
    val child = portalState.selectedChild
    val att = portalState.attendanceSummary

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(Brush.horizontalGradient(listOf(NavyDeep, NavyPrimary)))
                    .padding(20.dp)
            ) {
                Column {
                    Surface(color = GoldAcademic.copy(alpha = 0.22f), shape = MaterialTheme.shapes.extraSmall) {
                        Text(
                            text = session.role.portalTitle.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldAcademic,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Welcome, ${session.fullName}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${portalState.children.size} linked student(s) • Parent-child RLS active",
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite.copy(alpha = 0.85f),
                    )
                }
            }
        }

        if (portalState.transferredStudentNotices.isNotEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = AmberContainer),
                    border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.5f)),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Transferred Student Portal Notice",
                            style = MaterialTheme.typography.titleSmall,
                            color = AmberWarning,
                            fontWeight = FontWeight.Bold,
                        )
                        portalState.transferredStudentNotices.forEach { notice ->
                            Text(
                                text = "• $notice",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = "Historical records remain preserved with School Management.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item {
            ParentChildSelectorRow(session, portalState.children, portalState.selectedChildId, viewModel)
        }

        if (child == null) {
            item {
                ParentEmptyCard(
                    if (portalState.transferredStudentNotices.isNotEmpty()) {
                        "Active parent portal access is restricted because no active enrolled children remain on this account."
                    } else {
                        "No linked student profiles found for your account."
                    }
                )
            }
            return@LazyColumn
        }

        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(child.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "Admission No: ${child.admissionNumber} • Class ${child.className}-${child.sectionName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text("Academic Year: ${child.academicYearName}", style = MaterialTheme.typography.bodySmall)
                    Text("DOB: ${child.dateOfBirth} • Gender: ${child.gender.label}", style = MaterialTheme.typography.bodySmall)
                    Text("Emergency Contact: ${child.emergencyContact}", style = MaterialTheme.typography.bodySmall)
                    Text("Address: ${child.address}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatMetricCard(
                    title = "Attendance %",
                    value = String.format(Locale.US, "%.1f%%", att.percentage),
                    subtitle = "${att.presentDays + att.lateDays} of ${att.totalDays} days",
                    icon = Icons.Filled.CheckCircle,
                    accentColor = EmeraldSuccess,
                    modifier = Modifier.weight(1f),
                )
                StatMetricCard(
                    title = "Absence / Leave",
                    value = "${att.absentDays} / ${att.leaveDays}",
                    subtitle = "${att.lateDays} late arrival(s)",
                    icon = Icons.Filled.CheckCircle,
                    accentColor = AmberWarning,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Text("Recent Attendance Log", style = MaterialTheme.typography.titleMedium)
        }

        if (att.recentDays.isEmpty()) {
            item { ParentEmptyCard("No attendance entries recorded yet.") }
        } else {
            items(att.recentDays.take(10), key = { it.id }) { day ->
                val (bg, fg) = when (day.status) {
                    AttendanceStatus.PRESENT -> EmeraldContainer to EmeraldSuccess
                    AttendanceStatus.ABSENT -> CrimsonContainer to CrimsonError
                    AttendanceStatus.LATE -> AmberContainer to AmberWarning
                    AttendanceStatus.LEAVE -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
                }
                Card(
                    shape = MaterialTheme.shapes.small,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(day.date, style = MaterialTheme.typography.titleSmall)
                            if (day.remarks.isNotBlank()) {
                                Text(day.remarks, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Surface(color = bg, shape = MaterialTheme.shapes.extraSmall) {
                            Text(
                                text = day.status.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = fg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ParentHomeworkScreen(
    session: UserSession,
    portalState: ParentPortalState,
    viewModel: ParentPortalViewModel,
    modifier: Modifier = Modifier,
) {
    val child = portalState.selectedChild

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Homework & Assignments", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
            ParentChildSelectorRow(session, portalState.children, portalState.selectedChildId, viewModel)
        }

        if (child == null) {
            item { ParentEmptyCard("No linked student selected.") }
            return@LazyColumn
        }

        if (portalState.homeworkList.isEmpty()) {
            item {
                ParentEmptyCard("No homework assigned for Class ${child.className}-${child.sectionName} yet.")
            }
        } else {
            items(portalState.homeworkList, key = { it.id }) { hw ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.extraSmall) {
                                Text(
                                    text = hw.subjectName,
                                    style = MaterialTheme.typography.labelSmall,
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
                            HorizontalDivider()
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Document attached by teacher", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
