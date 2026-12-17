package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AnnouncementSummary
import com.example.domain.model.ManagementDashboardData
import com.example.domain.model.ParentDashboardData
import com.example.domain.model.TeacherDashboardData
import com.example.domain.model.UserSession
import com.example.ui.components.AnnouncementCard
import com.example.ui.components.StatMetricCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldAcademic
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.PureWhite

private data class ErpModuleSpec(
    val number: Int,
    val name: String,
    val phaseLabel: String,
    val isLiveInPhase1: Boolean,
)

private val erpModulesCatalog = listOf(
    ErpModuleSpec(1, "Dashboard", "Active • Live DB & Metrics", true),
    ErpModuleSpec(2, "Student Admissions", "Active • Unique Admission IDs", true),
    ErpModuleSpec(3, "Student Management", "Active • Search, Archive & Promote", true),
    ErpModuleSpec(4, "Teacher Management", "Active • Accounts & Assignments", true),
    ErpModuleSpec(5, "Parent Management", "Active • Child Links & Portal", true),
    ErpModuleSpec(6, "Classes and Sections", "Active • Nursery to 10th", true),
    ErpModuleSpec(7, "Subjects", "Active • Subject Catalog", true),
    ErpModuleSpec(8, "Attendance", "Active • Daily Register & History", true),
    ErpModuleSpec(9, "Fee Management", "Active • INR ₹, Receipts & Refunds", true),
    ErpModuleSpec(10, "Homework", "Active • Teacher CRUD & Parent View", true),
    ErpModuleSpec(11, "Examinations", "Active • Schedules & Approval", true),
    ErpModuleSpec(12, "Marks and Results", "Active • Report Cards & A4 PDF", true),
    ErpModuleSpec(13, "Timetable", "Active • Class & Period Scheduler", true),
    ErpModuleSpec(14, "Announcements", "Active • Role-Targeted Notices", true),
    ErpModuleSpec(15, "Notifications", "Active • Consent-Gated Channels", true),
    ErpModuleSpec(16, "Reports", "Active • CSV / Excel & A4 PDF", true),
    ErpModuleSpec(17, "Academic Year Settings", "Active • Configurable Year Dates", true),
    ErpModuleSpec(18, "School Settings", "Active • Profile & Grade Bands", true),
    ErpModuleSpec(19, "User Permissions", "Active • Strict RBAC & RLS", true),
    ErpModuleSpec(20, "Audit Logs", "Active • Full Activity Trail", true),
)

@Composable
fun ManagementDashboardContent(
    session: UserSession,
    data: ManagementDashboardData,
    selectedTab: Int,
    isWideScreen: Boolean,
    onUpdatePrincipalName: (String) -> Unit = {},
    onOpenTransferCertificates: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    when (selectedTab) {
        0 -> ManagementOverviewTab(
            session = session,
            data = data,
            isWideScreen = isWideScreen,
            onUpdatePrincipalName = onUpdatePrincipalName,
            onOpenTransferCertificates = onOpenTransferCertificates,
            modifier = modifier,
        )
        1 -> ManagementModulesTab(modifier)
        else -> AnnouncementsTab(data.announcements, modifier)
    }
}

@Composable
private fun ManagementOverviewTab(
    session: UserSession,
    data: ManagementDashboardData,
    isWideScreen: Boolean,
    onUpdatePrincipalName: (String) -> Unit,
    onOpenTransferCertificates: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showPrincipalDialog by remember { mutableStateOf(false) }

    if (showPrincipalDialog) {
        EditPrincipalNameDialog(
            currentName = data.principalName,
            onSave = { newName ->
                showPrincipalDialog = false
                onUpdatePrincipalName(newName)
            },
            onDismiss = { showPrincipalDialog = false },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            PortalWelcomeBanner(
                greetingName = data.principalName.ifBlank { session.fullName },
                roleTitle = session.role.portalTitle,
                metadataBadge = "Academic Year: ${data.academicYearLabel}",
            )
        }

        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.School,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "School Principal",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = data.principalName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("dashboard_principal_name_text"),
                        )
                        Text(
                            text = "Used on TC PDFs, Report Cards & Fee Receipts",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(
                        onClick = { showPrincipalDialog = true },
                        modifier = Modifier.testTag("change_principal_name_button"),
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Change")
                    }
                }
            }
        }

        item {
            val columns = if (isWideScreen) 3 else 2
            val metrics = listOf(
                Triple("Active Students", data.totalStudents.toString(), Icons.Filled.Groups to MaterialTheme.colorScheme.primary),
                Triple("Transferred (TC)", data.transferredStudentsCount.toString(), Icons.Filled.Description to AmberWarning),
                Triple("Total Teachers", data.totalTeachers.toString(), Icons.Filled.School to MaterialTheme.colorScheme.secondary),
                Triple("Total Classes", data.totalClasses.toString(), Icons.Filled.Class to GoldAcademic),
                Triple("Today's Attendance", data.todayAttendancePercent, Icons.Filled.FactCheck to EmeraldSuccess),
                Triple("Fees Collected", data.feesCollectedInr, Icons.Filled.AccountBalanceWallet to EmeraldSuccess),
                Triple("Pending Fees", data.pendingFeesInr, Icons.Filled.PendingActions to AmberWarning),
                Triple("Recent Admissions", data.recentAdmissionsCount.toString(), Icons.Filled.PersonAdd to MaterialTheme.colorScheme.primary),
            )

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                metrics.chunked(columns).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        rowItems.forEach { (label, value, iconPair) ->
                            StatMetricCard(
                                title = label,
                                value = value,
                                subtitle = if (session.isSandbox) "Sample preview" else "Live PostgreSQL",
                                icon = iconPair.first,
                                accentColor = iconPair.second,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(columns - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onOpenTransferCertificates,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_open_tc_button"),
            ) {
                Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Student Transfer Certificate (TC) & Archived Records")
            }
        }

        item {
            Text(
                text = "Recent Activities & Audit Trail",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        if (data.recentActivities.isEmpty()) {
            item {
                EmptySectionCard(message = "No audit log activity recorded yet.")
            }
        } else {
            items(data.recentActivities, key = { it.id }) { act ->
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = act.action,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Entity: ${act.entityType}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = act.timestampLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Latest School Announcements",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        items(data.announcements, key = { it.id }) { ann ->
            AnnouncementCard(announcement = ann)
        }
    }
}

@Composable
private fun ManagementModulesTab(modifier: Modifier = Modifier) {
    var searchQuery by remember { mutableStateOf("") }
    var onlyActivePhase1 by remember { mutableStateOf(false) }

    val filtered = remember(searchQuery, onlyActivePhase1) {
        erpModulesCatalog.filter { spec ->
            val matchesQuery = searchQuery.isBlank() ||
                spec.name.contains(searchQuery, ignoreCase = true) ||
                spec.phaseLabel.contains(searchQuery, ignoreCase = true)
            val matchesPhase = !onlyActivePhase1 || spec.isLiveInPhase1
            matchesQuery && matchesPhase
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Management ERP Modules (20 Core Modules)",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search modules") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("module_search_input"),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !onlyActivePhase1,
                    onClick = { onlyActivePhase1 = false },
                    label = { Text("All (20)") },
                )
                FilterChip(
                    selected = onlyActivePhase1,
                    onClick = { onlyActivePhase1 = true },
                    label = { Text("Phase 1 Active") },
                )
            }
        }

        items(filtered, key = { it.number }) { mod ->
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = mod.number.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mod.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = mod.phaseLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (mod.isLiveInPhase1) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (mod.isLiveInPhase1) {
                        Surface(color = EmeraldContainer, shape = MaterialTheme.shapes.extraSmall) {
                            Text(
                                text = "ACTIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSuccess,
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
fun TeacherDashboardContent(
    session: UserSession,
    data: TeacherDashboardData,
    selectedTab: Int,
    isWideScreen: Boolean,
    modifier: Modifier = Modifier,
) {
    when (selectedTab) {
        0 -> TeacherOverviewTab(session, data, isWideScreen, modifier)
        1 -> TeacherAssignedClassesTab(data, modifier)
        else -> AnnouncementsTab(data.announcements, modifier)
    }
}

@Composable
private fun TeacherOverviewTab(
    session: UserSession,
    data: TeacherDashboardData,
    isWideScreen: Boolean,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            PortalWelcomeBanner(
                greetingName = session.fullName,
                roleTitle = session.role.portalTitle,
                metadataBadge = "Staff ID: ${data.teacherCode} • ${data.qualification}",
            )
        }

        item {
            val cols = if (isWideScreen) 4 else 2
            val metrics = listOf(
                Triple("Assigned Classes", data.assignedClasses.size.toString(), Icons.Filled.Class to MaterialTheme.colorScheme.primary),
                Triple("Assigned Students", data.assignedStudentsCount.toString(), Icons.Filled.Groups to MaterialTheme.colorScheme.secondary),
                Triple("Today's Periods", data.upcomingPeriodsToday.toString(), Icons.Filled.CalendarToday to GoldAcademic),
                Triple("Pending Reviews", data.pendingHomeworkToReview.toString(), Icons.Filled.PendingActions to AmberWarning),
            )
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                metrics.chunked(cols).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        rowItems.forEach { (label, value, iconPair) ->
                            StatMetricCard(
                                title = label,
                                value = value,
                                subtitle = "Authorized scope only",
                                icon = iconPair.first,
                                accentColor = iconPair.second,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Authorized Classes & Subjects",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        if (data.assignedClasses.isEmpty()) {
            item {
                EmptySectionCard(message = "No classes have been assigned by Management yet.")
            }
        } else {
            items(data.assignedClasses, key = { it.id }) { cls ->
                AssignedClassCard(cls)
            }
        }

        item {
            Text(
                text = "School Announcements",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        items(data.announcements, key = { it.id }) { ann ->
            AnnouncementCard(announcement = ann)
        }
    }
}

@Composable
private fun TeacherAssignedClassesTab(
    data: TeacherDashboardData,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, data.assignedClasses) {
        data.assignedClasses.filter {
            query.isBlank() ||
                it.className.contains(query, ignoreCase = true) ||
                it.subjectName.contains(query, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "My Assigned Classes",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Filter by class or subject") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (filtered.isEmpty()) {
            item { EmptySectionCard(message = "No matching assigned classes found.") }
        } else {
            items(filtered, key = { it.id }) { cls ->
                AssignedClassCard(cls)
            }
        }
    }
}

@Composable
private fun AssignedClassCard(cls: com.example.domain.model.AssignedClassSummary) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "${cls.className}-${cls.sectionName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Class ${cls.className} • Section ${cls.sectionName}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Subject: ${cls.subjectName} • ${cls.studentCount} Students",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (cls.isClassTeacher) {
                Surface(color = EmeraldContainer, shape = MaterialTheme.shapes.extraSmall) {
                    Text(
                        text = "CLASS TEACHER",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldSuccess,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun ParentDashboardContent(
    session: UserSession,
    data: ParentDashboardData,
    selectedTab: Int,
    isWideScreen: Boolean,
    modifier: Modifier = Modifier,
) {
    when (selectedTab) {
        0 -> ParentOverviewTab(session, data, isWideScreen, modifier)
        1 -> ParentChildrenTab(data, modifier)
        else -> AnnouncementsTab(data.announcements, modifier)
    }
}

@Composable
private fun ParentOverviewTab(
    session: UserSession,
    data: ParentDashboardData,
    isWideScreen: Boolean,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            PortalWelcomeBanner(
                greetingName = session.fullName,
                roleTitle = session.role.portalTitle,
                metadataBadge = "Linked Children: ${data.linkedChildren.size} • RLS Protected",
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StatMetricCard(
                    title = "Linked Children",
                    value = data.linkedChildren.size.toString(),
                    subtitle = "Verified parent link",
                    icon = Icons.Filled.Badge,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                StatMetricCard(
                    title = "Unread Alerts",
                    value = data.unreadNotificationsCount.toString(),
                    subtitle = "In-app notifications",
                    icon = Icons.Filled.NotificationsActive,
                    accentColor = GoldAcademic,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Text(
                text = "My Linked Students",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        if (data.linkedChildren.isEmpty()) {
            item {
                EmptySectionCard(message = "No student records are linked to your parent profile yet.")
            }
        } else {
            items(data.linkedChildren, key = { it.id }) { child ->
                LinkedChildCard(child)
            }
        }

        item {
            Text(
                text = "School Announcements",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        items(data.announcements, key = { it.id }) { ann ->
            AnnouncementCard(announcement = ann)
        }
    }
}

@Composable
private fun ParentChildrenTab(
    data: ParentDashboardData,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Linked Student Profiles",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Only students explicitly linked via parent_students are accessible.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (data.linkedChildren.isEmpty()) {
            item { EmptySectionCard(message = "No linked students found.") }
        } else {
            items(data.linkedChildren, key = { it.id }) { child ->
                LinkedChildCard(child)
            }
        }
    }
}

@Composable
private fun LinkedChildCard(child: com.example.domain.model.LinkedChildSummary) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = child.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Admission No: ${child.admissionNumber}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(
                        text = "Class ${child.className}-${child.sectionName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    color = EmeraldContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Attendance: ${child.attendancePercent}",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldSuccess,
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Fees: ${child.pendingFeeInr}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnnouncementsTab(
    announcements: List<AnnouncementSummary>,
    modifier: Modifier = Modifier,
) {
    var selectedTarget by remember { mutableStateOf("all") }
    val targets = listOf("all", "management", "teacher", "parent")

    val filtered = remember(selectedTarget, announcements) {
        if (selectedTarget == "all") announcements
        else announcements.filter { it.targetRole.equals(selectedTarget, ignoreCase = true) || it.targetRole == "all" }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "School Announcements",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(targets) { target ->
                    FilterChip(
                        selected = selectedTarget == target,
                        onClick = { selectedTarget = target },
                        label = { Text(target.replaceFirstChar { it.uppercase() }) },
                    )
                }
            }
        }
        if (filtered.isEmpty()) {
            item { EmptySectionCard(message = "No announcements for this filter.") }
        } else {
            items(filtered, key = { it.id }) { ann ->
                AnnouncementCard(announcement = ann)
            }
        }
    }
}

@Composable
private fun PortalWelcomeBanner(
    greetingName: String,
    roleTitle: String,
    metadataBadge: String,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(Brush.horizontalGradient(listOf(NavyDeep, NavyPrimary)))
            .padding(20.dp)
    ) {
        Column {
            Surface(
                color = GoldAcademic.copy(alpha = 0.22f),
                shape = MaterialTheme.shapes.extraSmall,
            ) {
                Text(
                    text = roleTitle.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldAcademic,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Welcome, $greetingName",
                style = MaterialTheme.typography.headlineSmall,
                color = PureWhite,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = metadataBadge,
                style = MaterialTheme.typography.bodySmall,
                color = PureWhite.copy(alpha = 0.85f),
            )
        }
    }
}

@Composable
private fun EditPrincipalNameDialog(
    currentName: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember(currentName) { mutableStateOf(currentName) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change Principal Name", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Update the Principal's name. It will immediately update across the Dashboard, Transfer Certificate PDFs, Report Cards, and Fee Receipts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Principal Full Name *") },
                    placeholder = { Text("e.g., Dr. Suresh Deshmukh") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_principal_name_input"),
                )
                if (error != null) {
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().length < 2) {
                        error = "Please enter at least 2 characters."
                    } else {
                        onSave(name.trim())
                    }
                },
                modifier = Modifier.testTag("save_quick_principal_name_button"),
            ) {
                Text("Update Name")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun EmptySectionCard(message: String) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(20.dp),
        )
    }
}
