package com.daywell.app.feature.exercise

import androidx.compose.runtime.*
import com.daywell.app.core.model.WellnessRecord
import com.daywell.app.core.network.RecordApi
import com.daywell.app.data.repository.RecordRepository
import com.daywell.app.feature.goals.GoalsApi
import com.daywell.app.ui.components.RecordSummaryCard
import kotlinx.coroutines.CancellationException
import java.time.LocalDate

/** Replace the saved duration only when the original belongs to the selected day. @author D */
internal fun projectedExerciseMinutes(
    day: LocalDate, logged: Int, original: WellnessRecord?, draft: Int?,
): Int {
    val replaced = original?.takeIf { it.recordDay == day.toString() }?.durationMin ?: 0
    return (logged - replaced).coerceAtLeast(0) + (draft ?: 0)
}

/** @author D */
private data class ExerciseDay(val target: Int? = null, val total: Int? = null, val failed: Boolean = false)

/** Read-only preview. Keystrokes change the projection without refetching records. @author D */
@Composable
internal fun ExerciseSummary(
    form: ExerciseForm, original: WellnessRecord?, api: RecordApi, goals: GoalsApi?,
    enabled: Boolean, onGoals: (() -> Unit)?,
) {
    val minutes = form.minutes.toIntOrNull()?.takeIf { form.minutesValid }
    var refresh by remember { mutableIntStateOf(0) }
    val day = form.day
    // The signed-in graph owns both clients. Retrofit proxies are unreliable equality keys.
    val hasGoalsApi = goals != null
    var summary by remember(day, refresh, hasGoalsApi) { mutableStateOf<ExerciseDay?>(null) }
    LaunchedEffect(day, refresh, hasGoalsApi) {
        if (goals == null) return@LaunchedEffect
        summary = try {
            val target = checkNotNull(goals.read().body()).exerciseMin
            val total = if (target != null) RecordRepository(api).today(day).exerciseMin else null
            ExerciseDay(target, total)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            ExerciseDay(failed = true)
        }
    }
    RecordSummaryCard(
        sleep = false, minutes = minutes, goal = summary?.target,
        loading = hasGoalsApi && summary == null, enabled = enabled,
        onGoals = onGoals, onRetry = if (summary?.failed == true) ({ refresh++ }) else null,
        dayMinutes = summary?.total?.let { projectedExerciseMinutes(day, it, original, minutes) },
    )
}
