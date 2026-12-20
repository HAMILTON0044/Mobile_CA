package com.daywell.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.daywell.app.R
import com.daywell.app.core.model.RecordKind
import com.daywell.app.core.model.WellnessRecord
import com.daywell.app.core.network.RecordApi
import com.daywell.app.core.network.SessionApis
import com.daywell.app.feature.auth.AuthState
import com.daywell.app.feature.auth.AuthViewModel
import com.daywell.app.feature.auth.LoginScreen
import com.daywell.app.feature.auth.RestoreErrorScreen
import com.daywell.app.feature.dashboard.DashboardScreen
import com.daywell.app.feature.exercise.ExerciseNavigation
import com.daywell.app.feature.exercise.ExerciseScreen
import com.daywell.app.feature.goals.goalLabel
import com.daywell.app.feature.goals.GOALS
import com.daywell.app.feature.goals.GoalsScreen
import com.daywell.app.feature.history.HistoryScreen
import com.daywell.app.feature.profile.profileDestination
import com.daywell.app.feature.profile.PROFILE
import com.daywell.app.feature.sleep.SleepScreen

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
internal fun SignedInNavigation(apis: SessionApis, onLogout: () -> Unit) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    var sleepDetail by remember { mutableStateOf<WellnessRecord?>(null) }
    fun openRecord(record: WellnessRecord) {
        when (record.kind) {
            RecordKind.EXERCISE -> nav.navigate("${Routes.EXERCISE}/${record.id}") { launchSingleTop = true }
            RecordKind.SLEEP -> sleepDetail = record
        }
    }

    // Show returned sleep data read-only until the sleep editor accepts a record ID.
    sleepDetail?.let { record ->
        AlertDialog(
            onDismissRequest = { sleepDetail = null },
            title = { Text(stringResource(R.string.sleep)) },
            text = {
                Text(listOfNotNull(record.recordDay, goalLabel(record.durationMin, true), record.note)
                    .joinToString("\n"))
            },
            confirmButton = {
                TextButton(onClick = { sleepDetail = null }) { Text(stringResource(R.string.dw_close)) }
            },
        )
    }
    fun selectTab(target: String) {
        if (nav.currentDestination?.route == target) return
        nav.navigate(target) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    DayWellDock(route, ::selectTab, record = { target ->
        nav.navigate(target) { launchSingleTop = true }
    }) { padding ->
        NavHost(nav, startDestination = Routes.HOME, modifier = Modifier.padding(padding)) {
            composable(Routes.HOME) {
                DashboardScreen(
                    apis = apis,
                    onSleep = { nav.navigate(Routes.SLEEP) },
                    onExercise = { nav.navigate(Routes.EXERCISE) },
                    onReturnToLogin = onLogout,
                    onProfile = { selectTab(PROFILE) },
                    onGoals = { selectTab(GOALS) },
                    onHistory = {
                        // "View all" starts unfiltered. Switching tabs preserves filters.
                        nav.clearBackStack(Routes.HISTORY)
                        selectTab(Routes.HISTORY)
                    },
                    onRecord = ::openRecord,
                )
            }
            composable(Routes.SLEEP) { SleepScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.EXERCISE) { ExerciseNavigation(onBack = { nav.popBackStack() }, goals = apis.goals) }
            composable(
                Routes.EXERCISE_DETAIL,
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { detail ->
                ExerciseScreen(
                    onBack = { nav.popBackStack() },
                    recordId = requireNotNull(detail.arguments).getLong("id"),
                )
            }
            composable(Routes.HISTORY) {
                HistoryScreen(onRecord = ::openRecord, onExercise = { nav.navigate(Routes.EXERCISE) })
            }
            composable(GOALS) { GoalsScreen(apis.goals, apis.records) }
            profileDestination(apis.profile, onLogout)
        }
    }
}
