package com.daywell.app.feature.sleep

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.daywell.app.core.model.RecordKind
import com.daywell.app.core.model.WellnessRecord
import com.daywell.app.data.repository.RecordFilter
import com.daywell.app.feature.goals.GOALS
import com.daywell.app.feature.goals.GoalsApi
import com.daywell.app.feature.history.HistoryScreen
import com.daywell.app.navigation.Routes
import java.time.LocalDate

private const val SLEEP_HISTORY = "sleepHistory"

/** Each destination owns its own form so opening history never discards a draft. @author D */
internal fun NavGraphBuilder.sleepDestinations(
    nav: NavHostController, goals: GoalsApi, open: (WellnessRecord) -> Unit,
) {
    val back: () -> Unit = { nav.popBackStack() }
    val target: () -> Unit = { nav.navigate(GOALS) { launchSingleTop = true } }
    val history: (LocalDate?) -> Unit = { day ->
        nav.navigate(if (day == null) SLEEP_HISTORY else "$SLEEP_HISTORY?day=$day") { launchSingleTop = true }
    }
    composable(Routes.SLEEP) { SleepScreen(null, goals, back, history, target) }
    composable(
        "${Routes.SLEEP}/{id}",
        arguments = listOf(navArgument("id") { type = NavType.LongType }),
    ) { entry ->
        SleepScreen(requireNotNull(entry.arguments).getLong("id"), goals, back, history, target)
    }
    composable(
        "$SLEEP_HISTORY?day={day}",
        arguments = listOf(navArgument("day") { type = NavType.StringType; nullable = true; defaultValue = null }),
    ) { entry ->
        val day = entry.arguments?.getString("day")?.let { LocalDate.parse(it) }
        HistoryScreen(
            onRecord = open, onExercise = { nav.navigate(Routes.EXERCISE) },
            initialFilter = RecordFilter(RecordKind.SLEEP, day, day), onBack = back,
        )
    }
}
