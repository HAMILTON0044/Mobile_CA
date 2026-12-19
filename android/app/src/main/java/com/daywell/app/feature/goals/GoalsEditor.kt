package com.daywell.app.feature.goals

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.daywell.app.R

/** @author A */
internal data class GoalDraft(val hours: String, val minutes: String, val exercise: String) {
    private fun String.number() = if (isEmpty()) 0 else toIntOrNull()
    val hasSleep = hours.isNotEmpty() || minutes.isNotEmpty()
    val sleep = if (hasSleep && hours.number() in 0..24 && minutes.number() in 0..59) {
        ((hours.number() ?: 0) * 60 + (minutes.number() ?: 0)).takeIf { it in 1..1440 }
    } else null
    val activity = exercise.toIntOrNull()?.takeIf { it in 1..1440 }
    val badSleep = hasSleep && sleep == null
    val badExercise = exercise.isNotEmpty() && activity == null
}

/** @author A */
@Composable
internal fun goalLabel(minutes: Int?, asHours: Boolean): String = when {
    minutes == null -> stringResource(R.string.profile_empty)
    !asHours || minutes < 60 -> stringResource(R.string.goals_minutes_only, minutes)
    minutes % 60 == 0 -> stringResource(R.string.goals_hours_only, minutes / 60)
    else -> stringResource(R.string.goals_duration, minutes / 60, minutes % 60)
}

/** Reusable without a dashboard or profile dependency. @author A */
@Composable
internal fun GoalsEditor(
    current: DailyGoals, busy: Boolean, error: Int?, onSave: (DailyGoals) -> Unit,
) {
    var hours by rememberSaveable { mutableStateOf(current.sleepMin?.div(60)?.toString().orEmpty()) }
    var minutes by rememberSaveable { mutableStateOf(current.sleepMin?.rem(60)?.toString().orEmpty()) }
    var exercise by rememberSaveable { mutableStateOf(current.exerciseMin?.toString().orEmpty()) }
    val draft = GoalDraft(hours, minutes, exercise)
    val goals = DailyGoals(draft.sleep, draft.activity)
    val colors = MaterialTheme.colorScheme

    Text(stringResource(R.string.goals_intro), color = colors.onSurfaceVariant)
    GoalTitle(R.string.sleep, !busy && draft.hasSleep) { hours = ""; minutes = "" }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        GoalField(hours, R.string.goals_hours, busy, draft.badSleep, Modifier.weight(1f)) { hours = it }
        GoalField(minutes, R.string.goals_minutes, busy, draft.badSleep, Modifier.weight(1f)) { minutes = it }
    }
    if (draft.badSleep) Text(stringResource(R.string.goals_sleep_error), color = colors.error)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(420, 450, 480).forEach { length ->
            FilterChip(
                selected = draft.sleep == length, enabled = !busy,
                onClick = { hours = (length / 60).toString(); minutes = (length % 60).toString() },
                label = { Text(goalLabel(length, true)) },
            )
        }
    }
    HorizontalDivider()
    GoalTitle(R.string.exercise, !busy && exercise.isNotEmpty()) { exercise = "" }
    GoalField(exercise, R.string.goals_minutes, busy, draft.badExercise, Modifier.fillMaxWidth()) { exercise = it }
    if (draft.badExercise) Text(stringResource(R.string.goals_exercise_error), color = colors.error)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(15, 30, 60).forEach { length ->
            FilterChip(
                selected = draft.activity == length, enabled = !busy,
                onClick = { exercise = length.toString() },
                label = { Text(goalLabel(length, false)) },
            )
        }
    }
    if (error != null) Text(stringResource(error), color = colors.error)
    Button(
        onClick = { onSave(goals) }, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
        enabled = !busy && !draft.badSleep && !draft.badExercise && goals != current,
    ) { Text(stringResource(if (busy) R.string.profile_saving else R.string.profile_save)) }
}

/** @author A */
@Composable
private fun GoalTitle(label: Int, canClear: Boolean, clear: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
        TextButton(onClick = clear, enabled = canClear) { Text(stringResource(R.string.goals_clear)) }
    }
}

/** @author A */
@Composable
private fun GoalField(
    text: String, label: Int, busy: Boolean, invalid: Boolean, modifier: Modifier, change: (String) -> Unit,
) {
    OutlinedTextField(
        value = text, onValueChange = { if (it.all(Char::isDigit)) change(it) },
        modifier = modifier, enabled = !busy, singleLine = true,
        shape = MaterialTheme.shapes.medium, label = { Text(stringResource(label)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), isError = invalid,
    )
}
