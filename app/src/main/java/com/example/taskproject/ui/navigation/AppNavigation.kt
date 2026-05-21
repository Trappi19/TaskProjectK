package com.example.taskproject.ui.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.*
import androidx.navigation.compose.*
import com.example.taskproject.data.model.User
import com.example.taskproject.ui.screens.admin.AdminScreen
import com.example.taskproject.ui.screens.auth.LoginScreen
import com.example.taskproject.ui.screens.auth.RegisterScreen
import com.example.taskproject.ui.screens.calendar.CalendarScreen
import com.example.taskproject.ui.screens.dashboard.DashboardScreen
import com.example.taskproject.ui.screens.kanban.KanbanScreen
import com.example.taskproject.ui.screens.notifications.NotificationsScreen
import com.example.taskproject.ui.screens.profile.ProfileScreen
import com.example.taskproject.ui.screens.projects.ProjectsScreen
import com.example.taskproject.ui.screens.search.SearchScreen
import com.example.taskproject.ui.screens.tasks.PersonalTasksScreen
import com.example.taskproject.ui.theme.*
import com.example.taskproject.viewmodel.*

// Routes de navigation — chaque objet correspond à un écran de l'app
sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Register : Screen("register")
    object Projects : Screen("projects")
    // Kanban prend un projectId en paramètre dans l'URL
    object Kanban : Screen("kanban/{projectId}") {
        fun createRoute(projectId: String) = "kanban/$projectId"
    }
    object Dashboard : Screen("dashboard")
    // Calendar est lié à un projet spécifique
    object Calendar : Screen("calendar/{projectId}") {
        fun createRoute(projectId: String) = "calendar/$projectId"
    }
    object PersonalTasks : Screen("personal_tasks")
    object Profile : Screen("profile")
    object Admin : Screen("admin")
    object Notifications : Screen("notifications")
    object Search : Screen("search")
}

data class BottomNavItem(val route: String, val icon: ImageVector, val label: String)

// Items affichés dans la barre de navigation du bas
val bottomNavItems = listOf(
    BottomNavItem(Screen.Projects.route, Icons.Default.FolderOpen, "Projets"),
    BottomNavItem(Screen.Dashboard.route, Icons.Default.Dashboard, "Dashboard"),
    BottomNavItem(Screen.PersonalTasks.route, Icons.Default.CheckCircle, "Tâches"),
    BottomNavItem(Screen.Notifications.route, Icons.Default.Notifications, "Notifs"),
    BottomNavItem(Screen.Profile.route, Icons.Default.Person, "Profil")
)

// Routes "top-level" = celles où la bottom bar est visible
val topLevelRoutes = bottomNavItems.map { it.route }.toSet()

/**
 * Composable racine de la navigation.
 * Gère l'affichage conditionnel de la bottom bar et le routage auth vs app.
 */
@Composable
fun AppNavigation(
    authViewModel: AuthViewModel,
    isLoggedIn: Boolean,
    currentUser: User?
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // La bottom bar n'apparaît que sur les écrans principaux et si connecté
    val showBottomBar = isLoggedIn && currentRoute in topLevelRoutes

    Scaffold(
        containerColor = BgBase,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = BgSurface, tonalElevation = 0.dp) {
                    bottomNavItems.forEach { item ->
                        NavigationBarItem(
                            selected = currentRoute == item.route,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(Screen.Projects.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Gold,
                                selectedTextColor = Gold,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted,
                                indicatorColor = GoldMuted
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = if (isLoggedIn) Screen.Projects.route else Screen.Login.route,
            modifier = Modifier.padding(padding)
        ) {
            // Auth
            composable(Screen.Login.route) {
                LoginScreen(
                    viewModel = authViewModel,
                    onLoginSuccess = {
                        navController.navigate(Screen.Projects.route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    },
                    onNavigateToRegister = { navController.navigate(Screen.Register.route) }
                )
            }
            composable(Screen.Register.route) {
                RegisterScreen(
                    viewModel = authViewModel,
                    onRegisterSuccess = {
                        navController.navigate(Screen.Projects.route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    },
                    onNavigateToLogin = { navController.popBackStack() }
                )
            }

            // Main screens
            composable(Screen.Projects.route) {
                val vm: ProjectViewModel = viewModel()
                ProjectsScreen(
                    viewModel = vm,
                    userId = currentUser?.id ?: "",
                    onProjectClick = { projectId -> navController.navigate(Screen.Kanban.createRoute(projectId)) }
                )
            }

            composable(
                route = Screen.Kanban.route,
                arguments = listOf(navArgument("projectId") { type = NavType.StringType })
            ) { backStackEntry ->
                val projectId = backStackEntry.arguments?.getString("projectId") ?: return@composable
                // Clé unique par projet pour éviter que les VMs se partagent entre projets différents
                val kanbanVm: KanbanViewModel = viewModel(key = "kanban-$projectId")
                val projectVm: ProjectViewModel = viewModel(key = "project-$projectId")
                KanbanScreen(
                    projectId = projectId,
                    userId = currentUser?.id ?: "",
                    kanbanViewModel = kanbanVm,
                    projectViewModel = projectVm,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Dashboard.route) {
                val vm: DashboardViewModel = viewModel()
                DashboardScreen(viewModel = vm, userId = currentUser?.id ?: "")
            }

            composable(
                route = Screen.Calendar.route,
                arguments = listOf(navArgument("projectId") { type = NavType.StringType })
            ) { backStackEntry ->
                val projectId = backStackEntry.arguments?.getString("projectId") ?: return@composable
                val kanbanVm: KanbanViewModel = viewModel(key = "kanban-$projectId")
                CalendarScreen(viewModel = kanbanVm, projectId = projectId)
            }

            composable(Screen.PersonalTasks.route) {
                val vm: PersonalTaskViewModel = viewModel()
                PersonalTasksScreen(viewModel = vm, userId = currentUser?.id ?: "")
            }

            composable(Screen.Notifications.route) {
                val vm: NotificationViewModel = viewModel()
                NotificationsScreen(viewModel = vm, userId = currentUser?.id ?: "")
            }

            composable(Screen.Profile.route) {
                if (currentUser != null) {
                    val vm: ProfileViewModel = viewModel()
                    ProfileScreen(
                        viewModel = vm,
                        user = currentUser,
                        onLogout = {
                            authViewModel.logout()
                            navController.navigate(Screen.Login.route) {
                                popUpTo(0) { inclusive = true }
                            }
                        },
                        onUserUpdated = { updatedUser -> authViewModel.updateCurrentUser(updatedUser) }
                    )
                }
            }

            composable(Screen.Admin.route) {
                val vm: AdminViewModel = viewModel()
                AdminScreen(viewModel = vm)
            }

            composable(Screen.Search.route) {
                val vm: SearchViewModel = viewModel()
                SearchScreen(
                    viewModel = vm,
                    userId = currentUser?.id ?: "",
                    onTicketClick = { projectId, _ -> navController.navigate(Screen.Kanban.createRoute(projectId)) },
                    onProjectClick = { projectId -> navController.navigate(Screen.Kanban.createRoute(projectId)) }
                )
            }
        }
    }
}
