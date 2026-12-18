package com.example.myapplication.presentation.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.myapplication.presentation.auth.AuthRoute
import com.example.myapplication.presentation.components.SnackbarController
import com.example.myapplication.presentation.details.TaskDetailsRoute
import com.example.myapplication.presentation.edit.EditTaskRoute
import com.example.myapplication.presentation.quotes.QuotesRoute
import com.example.myapplication.presentation.settings.SettingsRoute
import com.example.myapplication.presentation.tasks.TasksRoute
import com.example.myapplication.presentation.timer.TimerRoute

/** Fraction of the screen width a new screen slides over. */
private const val SLIDE_DIVIDER = 6

@Composable
fun FocusFlowNavHost(
    isSignedIn: Boolean,
    onScreenViewed: (String) -> Unit,
    navController: NavHostController = rememberNavController(),
) {
    val hostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val snackbar = remember(hostState, scope) { SnackbarController(hostState, scope) }
    val startRoute = rememberSaveable { if (isSignedIn) Routes.TASKS else Routes.AUTH }
    val currentEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentEntry?.destination?.route

    Scaffold(
        // Each screen has its own Scaffold that handles the remaining insets.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            AnimatedVisibility(
                visible = TopLevelDestination.entries.any { it.route == currentRoute },
                enter = expandVertically(),
                exit = shrinkVertically(),
            ) {
                BottomBar(currentRoute, onSelect = navController::navigateToTopLevel)
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = startRoute,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
            enterTransition = { fadeIn() + slideInHorizontally { it / SLIDE_DIVIDER } },
            exitTransition = { fadeOut() },
            popEnterTransition = { fadeIn() },
            popExitTransition = { fadeOut() + slideOutHorizontally { it / SLIDE_DIVIDER } },
        ) {
            composable(Routes.AUTH) { AuthRoute(snackbar) }
            composable(Routes.TASKS) {
                TasksRoute(
                    snackbar = snackbar,
                    onOpenTask = { navController.navigate(Routes.taskDetails(it)) },
                    onStartTimer = { navController.navigate(Routes.timer(it)) },
                    onAddTask = { navController.navigate(Routes.editTask()) },
                )
            }
            composable(Routes.QUOTES) { QuotesRoute(snackbar) }
            composable(Routes.SETTINGS) { SettingsRoute(snackbar) }
            composable(
                route = Routes.TASK_DETAILS,
                arguments = listOf(navArgument(Routes.ARG_TASK_ID) { type = NavType.StringType }),
            ) {
                TaskDetailsRoute(
                    snackbar = snackbar,
                    onBack = navController::navigateBack,
                    onEdit = { navController.navigate(Routes.editTask(it)) },
                    onStartTimer = { navController.navigate(Routes.timer(it)) },
                )
            }
            composable(
                route = Routes.EDIT_TASK,
                arguments = listOf(
                    navArgument(Routes.ARG_TASK_ID) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
            ) {
                EditTaskRoute(snackbar = snackbar, onBack = navController::navigateBack)
            }
            composable(
                route = Routes.TIMER,
                arguments = listOf(navArgument(Routes.ARG_TASK_ID) { type = NavType.StringType }),
            ) {
                TimerRoute(snackbar = snackbar, onBack = navController::navigateBack)
            }
        }
    }

    // Signing in or out replaces the whole back stack, so Back never opens the other part of the app.
    LaunchedEffect(isSignedIn) {
        val isOnAuth = navController.currentDestination?.route == Routes.AUTH
        if (isSignedIn == isOnAuth) {
            navController.navigate(if (isSignedIn) Routes.TASKS else Routes.AUTH) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        }
    }
    LaunchedEffect(currentRoute) {
        // The route pattern has no task id in it, so analytics gets no user data.
        currentRoute?.let { onScreenViewed(it.substringBefore('?').substringBefore("/{")) }
    }
}

@Composable
private fun BottomBar(currentRoute: String?, onSelect: (String) -> Unit) {
    NavigationBar {
        TopLevelDestination.entries.forEach { destination ->
            NavigationBarItem(
                selected = destination.route == currentRoute,
                onClick = { onSelect(destination.route) },
                icon = { Icon(painterResource(destination.iconRes), contentDescription = null) },
                label = { Text(stringResource(destination.labelRes)) },
            )
        }
    }
}

private fun NavHostController.navigateToTopLevel(route: String) {
    navigate(route) {
        popUpTo(Routes.TASKS) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** A double tap on Back must not remove the last screen. */
private fun NavHostController.navigateBack() {
    if (previousBackStackEntry != null) popBackStack()
}
