package com.daywell.app.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.daywell.app.R
import com.daywell.app.feature.auth.LoginScreen
import com.daywell.app.feature.dashboard.DashboardScreen
import com.daywell.app.feature.exercise.ExerciseScreen
import com.daywell.app.feature.history.HistoryScreen
import com.daywell.app.feature.sleep.SleepScreen

/** @author D */
@Composable
fun AppNavigation() {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route

    Scaffold(
        bottomBar = {
            if (route == Routes.HOME || route == Routes.HISTORY) {
                NavigationBar {
                    NavigationBarItem(
                        selected = route == Routes.HOME,
                        onClick = { nav.popBackStack(Routes.HOME, inclusive = false) },
                        icon = { Icon(painterResource(R.drawable.ic_home), contentDescription = null) },
                        label = { Text(stringResource(R.string.home)) },
                    )
                    NavigationBarItem(
                        selected = route == Routes.HISTORY,
                        onClick = { nav.navigate(Routes.HISTORY) { launchSingleTop = true } },
                        icon = { Icon(painterResource(R.drawable.ic_history), contentDescription = null) },
                        label = { Text(stringResource(R.string.history)) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = Routes.LOGIN, modifier = Modifier.padding(padding)) {
            composable(Routes.LOGIN) {
                LoginScreen(onContinue = {
                    nav.navigate(Routes.HOME) { popUpTo(Routes.LOGIN) { inclusive = true } }
                })
            }
            composable(Routes.HOME) {
                DashboardScreen(
                    onSleep = { nav.navigate(Routes.SLEEP) },
                    onExercise = { nav.navigate(Routes.EXERCISE) },
                    onReturnToLogin = {
                        nav.navigate(Routes.LOGIN) { popUpTo(Routes.HOME) { inclusive = true } }
                    },
                )
            }
            composable(Routes.SLEEP) { SleepScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.EXERCISE) { ExerciseScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.HISTORY) { HistoryScreen() }
        }
    }
}
