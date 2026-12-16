package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.domain.model.UserRole
import com.example.ui.screens.DashboardShell
import com.example.ui.screens.LoginScreen
import com.example.ui.theme.IdealSchoolErpTheme
import com.example.ui.viewmodel.ErpViewModel

object ErpRoutes {
    const val ROUTE_LOGIN = "login"
    const val ROUTE_MANAGEMENT = "dashboard_management"
    const val ROUTE_TEACHER = "dashboard_teacher"
    const val ROUTE_PARENT = "dashboard_parent"

    fun routeForRole(role: UserRole): String = when (role) {
        UserRole.MANAGEMENT -> ROUTE_MANAGEMENT
        UserRole.TEACHER -> ROUTE_TEACHER
        UserRole.PARENT -> ROUTE_PARENT
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            IdealSchoolErpTheme {
                IdealSchoolErpApp()
            }
        }
    }
}

@Composable
fun IdealSchoolErpApp(
    viewModel: ErpViewModel = viewModel(),
) {
    val isInitialized by viewModel.isSessionInitialized.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    val loginState by viewModel.loginState.collectAsStateWithLifecycle()
    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()

    if (!isInitialized) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val navController = rememberNavController()
    val targetRoute = session?.let { ErpRoutes.routeForRole(it.role) } ?: ErpRoutes.ROUTE_LOGIN

    LaunchedEffect(targetRoute) {
        val current = navController.currentBackStackEntry?.destination?.route
        if (current != targetRoute) {
            navController.navigate(targetRoute) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = targetRoute,
    ) {
        composable(ErpRoutes.ROUTE_LOGIN) {
            LoginScreen(
                state = loginState,
                onEmailChanged = viewModel::onEmailChanged,
                onPasswordChanged = viewModel::onPasswordChanged,
                onFillCredentials = viewModel::fillCredentials,
                onSignInClick = viewModel::signIn,
            )
        }
        composable(ErpRoutes.ROUTE_MANAGEMENT) {
            session?.takeIf { it.role == UserRole.MANAGEMENT }?.let { active ->
                DashboardShell(
                    session = active,
                    dashboardState = dashboardState,
                    onRefresh = { viewModel.refreshDashboard(active) },
                    onSignOut = viewModel::signOut,
                )
            }
        }
        composable(ErpRoutes.ROUTE_TEACHER) {
            session?.takeIf { it.role == UserRole.TEACHER }?.let { active ->
                DashboardShell(
                    session = active,
                    dashboardState = dashboardState,
                    onRefresh = { viewModel.refreshDashboard(active) },
                    onSignOut = viewModel::signOut,
                )
            }
        }
        composable(ErpRoutes.ROUTE_PARENT) {
            session?.takeIf { it.role == UserRole.PARENT }?.let { active ->
                DashboardShell(
                    session = active,
                    dashboardState = dashboardState,
                    onRefresh = { viewModel.refreshDashboard(active) },
                    onSignOut = viewModel::signOut,
                )
            }
        }
    }
}
