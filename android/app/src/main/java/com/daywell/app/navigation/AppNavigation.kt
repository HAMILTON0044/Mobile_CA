package com.daywell.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.daywell.app.core.network.RecordApi
import com.daywell.app.core.network.SessionApis
import com.daywell.app.feature.auth.AuthState
import com.daywell.app.feature.auth.AuthViewModel
import com.daywell.app.feature.auth.LoginScreen
import com.daywell.app.feature.auth.RestoreErrorScreen
import com.daywell.app.feature.dashboard.DashboardScreen
import com.daywell.app.feature.exercise.ExerciseScreen
import com.daywell.app.feature.history.HistoryScreen
import com.daywell.app.feature.profile.ProfileEntry
import com.daywell.app.feature.profile.profileDestination
import com.daywell.app.feature.sleep.SleepScreen
import com.daywell.app.R

/** Available only within the current user's navigation graph. @author A */
val LocalRecordApi = staticCompositionLocalOf<RecordApi> { error("Sign in first") }

/** @author D, A */
@Composable
fun AppNavigation() {
    val auth: AuthViewModel = viewModel()
    val state by auth.state.collectAsStateWithLifecycle()
    when (val screen = state) {
        AuthState.Checking -> Scaffold { padding ->
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        AuthState.RestoreFailed -> RestoreErrorScreen(auth::restore, auth::logout)
        is AuthState.Login -> LoginScreen(screen, auth::login)
        is AuthState.Active -> key(screen.apis) {
            CompositionLocalProvider(LocalRecordApi provides screen.apis.records) {
                SignedInNavigation(screen.apis, auth::logout)
            }
        }
    }
}

/** @author D, A */
@Composable
private fun SignedInNavigation(apis: SessionApis, onLogout: () -> Unit) {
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
                    ProfileEntry(nav)
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = Routes.HOME, modifier = Modifier.padding(padding)) {
            composable(Routes.HOME) {
                DashboardScreen(
                    onSleep = { nav.navigate(Routes.SLEEP) },
                    onExercise = { nav.navigate(Routes.EXERCISE) },
                    onReturnToLogin = onLogout,
                )
            }
            composable(Routes.SLEEP) { SleepScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.EXERCISE) { ExerciseScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.HISTORY) { HistoryScreen() }
            profileDestination(nav, apis.profile, apis.goals, onLogout)
        }
    }
}
