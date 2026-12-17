package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Grading
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Grading
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.domain.model.DashboardUiState
import com.example.domain.model.UserRole
import com.example.domain.model.UserSession
import com.example.ui.components.ConnectionModeChip
import com.example.ui.components.SchoolCrestBadge
import com.example.ui.components.SignOutConfirmationDialog
import com.example.data.sandbox.Phase5And6SandboxStore
import com.example.ui.screens.management.ManagementAcademicsScreen
import com.example.ui.screens.management.ManagementFeesScreen
import com.example.ui.screens.management.ManagementParentsScreen
import com.example.ui.screens.management.ManagementReportsAndAdminScreen
import com.example.ui.screens.management.ManagementStudentsScreen
import com.example.ui.screens.management.ManagementTeachersScreen
import com.example.ui.screens.management.ManagementTransferCertificateScreen
import com.example.ui.screens.parent.ParentFeesScreen
import com.example.ui.screens.parent.ParentHomeworkScreen
import com.example.ui.screens.parent.ParentNotificationsScreen
import com.example.ui.screens.parent.ParentPortalOverviewScreen
import com.example.ui.screens.parent.ParentResultsScreen
import com.example.ui.screens.parent.ParentScheduleAndAlertsScreen
import com.example.ui.screens.parent.ParentTimetableScreen
import com.example.ui.screens.teacher.TeacherAttendanceScreen
import com.example.ui.screens.teacher.TeacherExamsMarksScreen
import com.example.ui.screens.teacher.TeacherHomeworkScreen
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.PureWhite
import com.example.ui.viewmodel.AdminReportsViewModel
import com.example.ui.viewmodel.FeeManagementViewModel
import com.example.ui.viewmodel.ManagementDirectoryViewModel
import com.example.ui.viewmodel.ParentPortalViewModel
import com.example.ui.viewmodel.TeacherPortalViewModel

private data class PortalNavTab(
    val id: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardShell(
    session: UserSession,
    dashboardState: DashboardUiState,
    externalMessage: String? = null,
    onConsumeExternalMessage: () -> Unit = {},
    onRefresh: () -> Unit,
    onChangePasswordClick: () -> Unit = {},
    onPrincipalNameSynced: (String) -> Unit = {},
    onSignOut: () -> Unit,
    managementViewModel: ManagementDirectoryViewModel = viewModel(),
    teacherViewModel: TeacherPortalViewModel = viewModel(),
    parentViewModel: ParentPortalViewModel = viewModel(),
    feeViewModel: FeeManagementViewModel = viewModel(),
    adminViewModel: AdminReportsViewModel = viewModel(),
) {
    var selectedTab by rememberSaveable(session.role) { mutableStateOf("overview") }
    var directorySubTab by rememberSaveable { mutableIntStateOf(0) }
    var showSignOutDialog by rememberSaveable { mutableStateOf(false) }

    val directoryState by managementViewModel.state.collectAsStateWithLifecycle()
    val teacherState by teacherViewModel.state.collectAsStateWithLifecycle()
    val parentState by parentViewModel.state.collectAsStateWithLifecycle()
    val feeState by feeViewModel.state.collectAsStateWithLifecycle()
    val adminState by adminViewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(session.userId, session.role) {
        selectedTab = "overview"
        when (session.role) {
            UserRole.MANAGEMENT -> {
                managementViewModel.loadDirectory(session)
                feeViewModel.loadFees(session)
                adminViewModel.loadAdminData(session)
            }
            UserRole.TEACHER -> teacherViewModel.loadPortal(session)
            UserRole.PARENT -> parentViewModel.loadPortal(session)
        }
    }

    LaunchedEffect(session.userId, session.role, parentState.children) {
        if (session.role == UserRole.PARENT && parentState.children.isNotEmpty()) {
            feeViewModel.loadFees(session, parentState.children.map { it.studentId }.toSet())
        }
    }

    LaunchedEffect(directoryState.feedbackMessage, directoryState.errorMessage) {
        val msg = directoryState.errorMessage ?: directoryState.feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            managementViewModel.clearMessages()
            onRefresh()
        }
    }

    LaunchedEffect(teacherState.feedbackMessage, teacherState.errorMessage) {
        val msg = teacherState.errorMessage ?: teacherState.feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            teacherViewModel.clearMessages()
            onRefresh()
        }
    }

    LaunchedEffect(parentState.feedbackMessage, parentState.errorMessage) {
        val msg = parentState.errorMessage ?: parentState.feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            parentViewModel.clearMessages()
        }
    }

    LaunchedEffect(feeState.feedbackMessage, feeState.errorMessage) {
        val msg = feeState.errorMessage ?: feeState.feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            feeViewModel.clearMessages()
            onRefresh()
        }
    }

    LaunchedEffect(adminState.feedbackMessage, adminState.errorMessage) {
        val msg = adminState.errorMessage ?: adminState.feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            adminViewModel.clearMessages()
            onRefresh()
        }
    }

    LaunchedEffect(externalMessage) {
        if (externalMessage != null) {
            snackbarHostState.showSnackbar(externalMessage)
            onConsumeExternalMessage()
        }
    }

    BackHandler(enabled = selectedTab != "overview") {
        selectedTab = "overview"
    }

    if (showSignOutDialog) {
        SignOutConfirmationDialog(
            onConfirm = {
                showSignOutDialog = false
                onSignOut()
            },
            onDismiss = { showSignOutDialog = false },
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 640.dp

        val tabs = when (session.role) {
            UserRole.MANAGEMENT -> if (isWideScreen) {
                listOf(
                    PortalNavTab("overview", "Overview", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
                    PortalNavTab("students", "Students", Icons.Filled.Groups, Icons.Outlined.Groups),
                    PortalNavTab("tc", "Transfer / TC", Icons.Filled.SwapHoriz, Icons.Outlined.SwapHoriz),
                    PortalNavTab("teachers", "Teachers", Icons.Filled.School, Icons.Outlined.School),
                    PortalNavTab("parents", "Parents", Icons.Filled.FamilyRestroom, Icons.Outlined.FamilyRestroom),
                    PortalNavTab("fees", "Fees", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
                    PortalNavTab("academics", "Academics", Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
                    PortalNavTab("admin", "Reports", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings),
                )
            } else {
                listOf(
                    PortalNavTab("overview", "Overview", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
                    PortalNavTab("directory", "Directory", Icons.Filled.Groups, Icons.Outlined.Groups),
                    PortalNavTab("fees", "Fees", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
                    PortalNavTab("academics", "Academics", Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
                    PortalNavTab("admin", "Admin", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings),
                )
            }

            UserRole.TEACHER -> listOf(
                PortalNavTab("overview", "Dashboard", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
                PortalNavTab("attendance", "Attendance", Icons.Filled.FactCheck, Icons.Outlined.FactCheck),
                PortalNavTab("homework", "Homework", Icons.AutoMirrored.Filled.Assignment, Icons.AutoMirrored.Outlined.Assignment),
                PortalNavTab("exams", "Exams", Icons.Filled.Grading, Icons.Outlined.Grading),
                PortalNavTab("notices", "Notices", Icons.Filled.Campaign, Icons.Outlined.Campaign),
            )

            UserRole.PARENT -> if (isWideScreen) {
                listOf(
                    PortalNavTab("overview", "Overview", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
                    PortalNavTab("homework", "Homework", Icons.AutoMirrored.Filled.Assignment, Icons.AutoMirrored.Outlined.Assignment),
                    PortalNavTab("results", "Results", Icons.Filled.Assessment, Icons.Outlined.Assessment),
                    PortalNavTab("fees", "Fees", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
                    PortalNavTab("timetable", "Timetable", Icons.Filled.Schedule, Icons.Outlined.Schedule),
                    PortalNavTab("alerts", "Alerts", Icons.Filled.Notifications, Icons.Outlined.Notifications),
                )
            } else {
                listOf(
                    PortalNavTab("overview", "Overview", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
                    PortalNavTab("homework", "Homework", Icons.AutoMirrored.Filled.Assignment, Icons.AutoMirrored.Outlined.Assignment),
                    PortalNavTab("results", "Results", Icons.Filled.Assessment, Icons.Outlined.Assessment),
                    PortalNavTab("fees", "Fees", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
                    PortalNavTab("alerts", "Alerts", Icons.Filled.Notifications, Icons.Outlined.Notifications),
                )
            }
        }

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = NavyDeep,
                        titleContentColor = PureWhite,
                        actionIconContentColor = PureWhite,
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SchoolCrestBadge(sizeDp = 34)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.school_full_name),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = session.role.displayLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite.copy(alpha = 0.80f),
                                    maxLines = 1,
                                )
                            }
                        }
                    },
                    actions = {
                        if (isWideScreen) {
                            ConnectionModeChip(
                                isLiveSupabase = !session.isSandbox,
                                modifier = Modifier.padding(end = 4.dp),
                            )
                        }
                        IconButton(
                            onClick = {
                                onRefresh()
                                when (session.role) {
                                    UserRole.MANAGEMENT -> {
                                        managementViewModel.loadDirectory(session)
                                        feeViewModel.loadFees(session)
                                        adminViewModel.loadAdminData(session)
                                    }
                                    UserRole.TEACHER -> teacherViewModel.loadPortal(session)
                                    UserRole.PARENT -> parentViewModel.loadPortal(session)
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("refresh_dashboard_button"),
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Refresh Dashboard")
                        }
                        IconButton(
                            onClick = onChangePasswordClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("change_password_button"),
                        ) {
                            Icon(Icons.Filled.Key, contentDescription = "Change Password")
                        }
                        IconButton(
                            onClick = { showSignOutDialog = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("sign_out_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out")
                        }
                    },
                )
            },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        tabs.forEach { tab ->
                            val selected = selectedTab == tab.id
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = tab.id },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("bottom_nav_${tab.id}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                if (isWideScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        tabs.forEach { tab ->
                            val selected = selectedTab == tab.id
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = tab.id },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_nav_${tab.id}"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when {
                        session.role == UserRole.MANAGEMENT && selectedTab != "overview" -> {
                            val currentSchoolSettings = adminState.schoolSettings ?: Phase5And6SandboxStore.getSchoolSettings()
                            when (selectedTab) {
                                "directory" -> Column(modifier = Modifier.fillMaxSize()) {
                                    LazyRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        item { FilterChip(selected = directorySubTab == 0, onClick = { directorySubTab = 0 }, label = { Text("Students") }) }
                                        item { FilterChip(selected = directorySubTab == 1, onClick = { directorySubTab = 1 }, label = { Text("Teachers") }) }
                                        item { FilterChip(selected = directorySubTab == 2, onClick = { directorySubTab = 2 }, label = { Text("Parents") }) }
                                        item {
                                            FilterChip(
                                                selected = directorySubTab == 3,
                                                onClick = { directorySubTab = 3 },
                                                label = { Text("Transfer / TC") },
                                                modifier = Modifier.testTag("directory_subtab_tc"),
                                            )
                                        }
                                    }
                                    when (directorySubTab) {
                                        0 -> ManagementStudentsScreen(session, directoryState, managementViewModel, currentSchoolSettings, modifier = Modifier.weight(1f))
                                        1 -> ManagementTeachersScreen(session, directoryState, managementViewModel, modifier = Modifier.weight(1f))
                                        2 -> ManagementParentsScreen(session, directoryState, managementViewModel, modifier = Modifier.weight(1f))
                                        else -> ManagementTransferCertificateScreen(session, directoryState, currentSchoolSettings, managementViewModel, modifier = Modifier.weight(1f))
                                    }
                                }
                                "students" -> ManagementStudentsScreen(session, directoryState, managementViewModel, currentSchoolSettings)
                                "tc" -> ManagementTransferCertificateScreen(session, directoryState, currentSchoolSettings, managementViewModel)
                                "teachers" -> ManagementTeachersScreen(session, directoryState, managementViewModel)
                                "parents" -> ManagementParentsScreen(session, directoryState, managementViewModel)
                                "fees" -> ManagementFeesScreen(session, feeState, directoryState, feeViewModel)
                                "academics" -> ManagementAcademicsScreen(session, directoryState, managementViewModel, adminState, adminViewModel)
                                else -> ManagementReportsAndAdminScreen(
                                    session = session,
                                    adminState = adminState,
                                    feeState = feeState,
                                    directory = directoryState,
                                    viewModel = adminViewModel,
                                    onPrincipalNameSynced = onPrincipalNameSynced,
                                )
                            }
                        }

                        session.role == UserRole.TEACHER && selectedTab != "overview" && selectedTab != "notices" -> {
                            if (teacherState.isLoading && teacherState.assignments.isEmpty()) {
                                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                            } else {
                                when (selectedTab) {
                                    "attendance" -> TeacherAttendanceScreen(session, teacherState, teacherViewModel)
                                    "homework" -> TeacherHomeworkScreen(session, teacherState, teacherViewModel)
                                    else -> TeacherExamsMarksScreen(session, teacherState, teacherViewModel)
                                }
                            }
                        }

                        session.role == UserRole.PARENT -> {
                            if (parentState.isLoading && parentState.children.isEmpty()) {
                                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                            } else {
                                when (selectedTab) {
                                    "overview" -> ParentPortalOverviewScreen(session, parentState, parentViewModel)
                                    "homework" -> ParentHomeworkScreen(session, parentState, parentViewModel)
                                    "results" -> ParentResultsScreen(session, parentState, parentViewModel)
                                    "fees" -> ParentFeesScreen(session, parentState, feeState, parentViewModel, feeViewModel)
                                    "timetable" -> ParentTimetableScreen(session, parentState, parentViewModel)
                                    else -> if (isWideScreen) {
                                        ParentNotificationsScreen(session, parentState, parentViewModel)
                                    } else {
                                        ParentScheduleAndAlertsScreen(session, parentState, parentViewModel)
                                    }
                                }
                            }
                        }

                        else -> {
                            when (dashboardState) {
                                is DashboardUiState.Loading -> {
                                    Column(
                                        modifier = Modifier.align(Alignment.Center),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        CircularProgressIndicator()
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = "Loading ${session.role.portalTitle}...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                is DashboardUiState.Error -> {
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Text(
                                            text = dashboardState.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                        Button(onClick = onRefresh) {
                                            Text("Retry")
                                        }
                                    }
                                }

                                is DashboardUiState.ManagementReady -> {
                                    if (session.role == UserRole.MANAGEMENT) {
                                        ManagementDashboardContent(
                                            session = session,
                                            data = dashboardState.data,
                                            selectedTab = 0,
                                            isWideScreen = isWideScreen,
                                            onUpdatePrincipalName = { newName ->
                                                adminViewModel.updatePrincipalName(session, newName) { synced ->
                                                    onPrincipalNameSynced(synced)
                                                }
                                            },
                                            onOpenTransferCertificates = {
                                                if (isWideScreen) {
                                                    selectedTab = "tc"
                                                } else {
                                                    selectedTab = "directory"
                                                    directorySubTab = 3
                                                }
                                            },
                                        )
                                    }
                                }

                                is DashboardUiState.TeacherReady -> {
                                    if (session.role == UserRole.TEACHER) {
                                        TeacherDashboardContent(
                                            session = session,
                                            data = dashboardState.data,
                                            selectedTab = if (selectedTab == "notices") 2 else 0,
                                            isWideScreen = isWideScreen,
                                        )
                                    }
                                }

                                is DashboardUiState.ParentReady -> Unit
                            }
                        }
                    }
                }
            }
        }
    }
}
