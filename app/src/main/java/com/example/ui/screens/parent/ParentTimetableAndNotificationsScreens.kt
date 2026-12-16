package com.example.ui.screens.parent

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.example.domain.model.ParentPortalState
import com.example.domain.model.UserSession
import com.example.ui.components.AnnouncementCard
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.viewmodel.ParentPortalViewModel

@Composable
fun ParentTimetableScreen(
    session: UserSession,
    portalState: ParentPortalState,
    viewModel: ParentPortalViewModel,
    modifier: Modifier = Modifier,
) {
    var selectedDay by remember { mutableIntStateOf(0) } // 0 = All days, 1..6 = Mon..Sat
    val days = listOf(0 to "All", 1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat")

    val filteredSlots = remember(portalState.timetableSlots, selectedDay) {
        portalState.timetableSlots.filter { selectedDay == 0 || it.dayOfWeek == selectedDay }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Class Timetable", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
            ParentChildSelectorRow(session, portalState.children, portalState.selectedChildId, viewModel)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(days) { (dayVal, label) ->
                    FilterChip(
                        selected = selectedDay == dayVal,
                        onClick = { selectedDay = dayVal },
                        label = { Text(label) },
                    )
                }
            }
        }

        if (filteredSlots.isEmpty()) {
            item { ParentEmptyCard("No timetable periods scheduled for this selection.") }
        } else {
            items(filteredSlots, key = { it.id }) { slot ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = slot.dayName.take(3).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "P${slot.periodNumber}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = slot.subjectName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Teacher: ${slot.teacherName.ifBlank { "Assigned Faculty" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${slot.startTime}-${slot.endTime}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ParentNotificationsScreen(
    session: UserSession,
    portalState: ParentPortalState,
    viewModel: ParentPortalViewModel,
    modifier: Modifier = Modifier,
) {
    var prefsDraft by remember(portalState.preferences) { mutableStateOf(portalState.preferences) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Notifications & Preferences", style = MaterialTheme.typography.titleLarge)
        }

        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Notification Channels & Parental Consent", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("In-App Notifications", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = prefsDraft.inAppEnabled,
                            onCheckedChange = { prefsDraft = prefsDraft.copy(inAppEnabled = it) },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Parental Consent (SMS & WhatsApp)", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "Required before enabling SMS/WhatsApp alerts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = prefsDraft.parentalConsentGranted,
                            onCheckedChange = { granted ->
                                prefsDraft = prefsDraft.copy(
                                    parentalConsentGranted = granted,
                                    smsEnabled = if (granted) prefsDraft.smsEnabled else false,
                                    whatsappEnabled = if (granted) prefsDraft.whatsappEnabled else false,
                                )
                            },
                            modifier = Modifier.testTag("parental_consent_switch"),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("SMS Alerts", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = prefsDraft.smsEnabled,
                            enabled = prefsDraft.parentalConsentGranted,
                            onCheckedChange = { prefsDraft = prefsDraft.copy(smsEnabled = it) },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("WhatsApp Alerts", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = prefsDraft.whatsappEnabled,
                            enabled = prefsDraft.parentalConsentGranted,
                            onCheckedChange = { prefsDraft = prefsDraft.copy(whatsappEnabled = it) },
                        )
                    }

                    Surface(color = AmberContainer, shape = MaterialTheme.shapes.small) {
                        Text(
                            text = "SMS & WhatsApp dispatch requires authorized provider credentials and approved templates configured in Supabase Edge Functions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberWarning,
                            modifier = Modifier.padding(10.dp),
                        )
                    }

                    Button(
                        onClick = { viewModel.savePreferences(session, prefsDraft) },
                        enabled = !portalState.isSubmitting,
                        modifier = Modifier.fillMaxWidth().testTag("save_preferences_button"),
                    ) {
                        Text(if (portalState.isSubmitting) "Saving..." else "Save Preferences")
                    }
                }
            }
        }

        item {
            Text("In-App Alerts", style = MaterialTheme.typography.titleMedium)
        }

        if (portalState.notifications.isEmpty()) {
            item { ParentEmptyCard("No notifications right now.") }
        } else {
            items(portalState.notifications, key = { it.id }) { notif ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(
                        containerColor = if (notif.isRead) MaterialTheme.colorScheme.surface
                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable {
                            if (!notif.isRead) viewModel.markNotificationRead(session, notif.id)
                        },
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = if (notif.isRead) Icons.Filled.MarkEmailRead else Icons.Filled.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(notif.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(notif.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = notif.createdLabel + if (!notif.isRead) " • Tap to mark read" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }

        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text("School Announcements", style = MaterialTheme.typography.titleMedium)
        }

        items(portalState.announcements, key = { it.id }) { ann ->
            AnnouncementCard(announcement = ann)
        }
    }
}

@Composable
fun ParentScheduleAndAlertsScreen(
    session: UserSession,
    portalState: ParentPortalState,
    viewModel: ParentPortalViewModel,
    modifier: Modifier = Modifier,
) {
    var mode by remember { mutableIntStateOf(0) }
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = mode == 0,
                onClick = { mode = 0 },
                label = { Text("Alerts & Consent") },
                modifier = Modifier.testTag("parent_hub_alerts_chip"),
            )
            FilterChip(
                selected = mode == 1,
                onClick = { mode = 1 },
                label = { Text("Class Timetable") },
                modifier = Modifier.testTag("parent_hub_timetable_chip"),
            )
        }
        if (mode == 0) {
            ParentNotificationsScreen(session, portalState, viewModel, modifier = Modifier.weight(1f))
        } else {
            ParentTimetableScreen(session, portalState, viewModel, modifier = Modifier.weight(1f))
        }
    }
}

