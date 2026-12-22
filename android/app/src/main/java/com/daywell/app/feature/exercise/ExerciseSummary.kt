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

/** Read-only preview. Keystrokes change the projection without refetching records. @author D */
@Composable
internal fun ExerciseSummary(
    form: ExerciseForm, original: WellnessRecord?, api: RecordApi, goals: GoalsApi?,
    enabled: Boolean, onGoals: (() -> Unit)?,
) {
    val minutes = form.minutes.toIntOrNull()?.takeIf { form.minutesValid }
    var refresh by remember { mutableIntStateOf(0) }
    val day = form.day
    var target by remember(goals, refresh) { mutableStateOf<Int?>(null) }
    var total by remember(api, day, refresh) { mutableStateOf<Int?>(null) }
    var failed by remember(api, day, refresh) { mutableStateOf(false) }
    var loading by remember(api, day, refresh) { mutableStateOf(goals != null) }
    LaunchedEffect(goals, api, day, refresh) {
        if (goals == null) return@LaunchedEffect
        try {
            target = checkNotNull(goals.read().body()).exerciseMin
            if (target != null) total = RecordRepository(api).today(day).exerciseMin
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            failed = true
        } finally {
            loading = false
        }
    }
    RecordSummaryCard(
        sleep = false, minutes = minutes, goal = target, loading = loading, enabled = enabled,
        onGoals = onGoals, onRetry = if (failed) ({ refresh++ }) else null,
        dayMinutes = total?.let { projectedExerciseMinutes(day, it, original, minutes) },
    )
}
