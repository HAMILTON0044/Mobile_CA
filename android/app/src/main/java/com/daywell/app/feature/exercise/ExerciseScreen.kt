package com.daywell.app.feature.exercise

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.daywell.app.R
import com.daywell.app.core.network.RecordApi
import com.daywell.app.core.recordToday
import com.daywell.app.feature.goals.GoalsApi
import com.daywell.app.navigation.LocalRecordApi
import com.daywell.app.ui.components.*

/** @author D (original navigation entry), C (exercise implementation). */
@Composable
fun ExerciseScreen(onBack: () -> Unit) {
    ExerciseNavigation(onBack)
}

/** @author C, D. A caller with an existing record can open its details by ID. */
@Composable
fun ExerciseScreen(
    onBack: () -> Unit,
    recordId: Long?,
    onSaved: () -> Unit = onBack,
    api: RecordApi = LocalRecordApi.current,
    onHistory: (() -> Unit)? = null,
    goals: GoalsApi? = null,
    onGoals: (() -> Unit)? = null,
) {
    val vm = viewModel<ExerciseViewModel>(key = "exercise-$recordId") { ExerciseViewModel(api, recordId) }
    val state by vm.state.collectAsStateWithLifecycle()
    var confirm by rememberSaveable { mutableStateOf(false) }
    val editingExisting = state.editing && state.record != null
    val context = LocalContext.current
    var discard by rememberSaveable { mutableStateOf<String?>(null) }
    val leave: () -> Unit = {
        if (!state.busy) {
            if (editingExisting) vm.cancelEdit() else onBack()
        }
    }
    val back: () -> Unit = {
        if (vm.hasChanges()) discard = "back" else leave()
    }
    if (discard != null) {
        RecordConfirmation(
            deleting = false, title = R.string.ex_discard_title, message = stringResource(R.string.ex_discard_body),
            onDismiss = { discard = null },
            onConfirm = {
                val destination = discard
                discard = null
                when (destination) {
                    "history" -> onHistory?.invoke()
                    "reload" -> vm.load()
                    else -> leave()
                }
            },
        )
    }
    BackHandler { back() }
    LaunchedEffect(state.saved) {
        if (state.saved) {
            Toast.makeText(context, if (state.editing) R.string.ex_saved else R.string.ex_removed, Toast.LENGTH_SHORT).show()
            onSaved()
        }
    }

    val problem = state.problem
    val record = state.record
    RecordEditorLayout(
        title = when {
            recordId == null -> R.string.dw_log
            state.editing -> R.string.ex_edit_title
            else -> R.string.ex_detail
        },
        editing = state.editing, busy = state.busy, onBack = back,
        onHistory = onHistory?.let { show ->
            { if (vm.hasChanges()) discard = "history" else show() }
        },
        status = {
            if (problem != null) {
                val message = when (problem) {
                    Problem.INVALID -> R.string.ex_invalid
                    Problem.SESSION -> R.string.ex_session
                    Problem.MISSING -> R.string.ex_missing
                    Problem.CONFLICT -> R.string.ex_conflict
                    Problem.RETRY -> R.string.ex_later
                    Problem.NETWORK -> R.string.ex_network
                }
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.medium) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text(state.detail ?: stringResource(message))
                        if (problem == Problem.MISSING || (problem == Problem.CONFLICT && recordId == null)) {
                            TextButton(onClick = onSaved) { Text(stringResource(R.string.ex_return)) }
                        } else if (recordId != null && (problem == Problem.CONFLICT || state.record == null)) {
                            TextButton(onClick = {
                                if (vm.hasChanges()) discard = "reload" else vm.load()
                            }) { Text(stringResource(R.string.ex_reload)) }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        },
    ) {
        if (problem != Problem.MISSING && !state.saved && (state.editing || record != null)) {
            val enabled = !state.busy && problem != Problem.CONFLICT
            ExerciseSummary(state.form, record, api, goals, !state.busy, onGoals)
            if (state.editing) {
                ExerciseFields(state.form, state.validate, enabled, vm::change)
                RecordEditActions(
                    saveLabel = if (recordId == null) R.string.ex_save else R.string.ex_changes,
                    canSave = enabled && state.form.valid, canCancel = !state.busy,
                    onSave = vm::save, onCancel = back,
                )
            } else if (record != null) {
                RecordDetails(R.string.ex_when, state.form.day, record.note.orEmpty(), record.activity)
                RecordDetailActions(R.string.ex_edit_title, enabled, vm::edit, { confirm = true })
            }
        }
    }
    if (confirm && record != null) {
        RecordConfirmation(
            deleting = true, title = R.string.ex_prompt,
            message = stringResource(R.string.ex_confirm, record.activity.orEmpty(), record.durationMin,
                state.form.day.format(fullRecordDate)),
            onDismiss = { confirm = false },
            onConfirm = { confirm = false; vm.delete() },
        )
    }
}

/** @author C, D */
@Composable
private fun ExerciseFields(form: ExerciseForm, validate: Boolean, enabled: Boolean, change: (ExerciseForm) -> Unit) {
    RecordDateField(R.string.ex_when, form.day, enabled) { change(form.copy(day = it)) }
    if (form.day.isAfter(recordToday())) {
        Text(stringResource(R.string.ex_future), color = MaterialTheme.colorScheme.error)
    }
    val activityError = (validate || form.activity.isNotEmpty()) && !form.activityValid
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.ex_activity), style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (name in androidx.compose.ui.res.stringArrayResource(R.array.ex_choices)) {
                FilterChip(selected = form.activity == name, enabled = enabled,
                    onClick = { change(form.copy(activity = name)) }, label = { Text(name) })
            }
        }
        OutlinedTextField(
            value = form.activity, onValueChange = { change(form.copy(activity = it)) },
            label = { Text(stringResource(R.string.ex_custom)) },
            placeholder = { Text(stringResource(R.string.ex_example)) },
            modifier = Modifier.fillMaxWidth().testTag("activity"), enabled = enabled,
            shape = MaterialTheme.shapes.medium, isError = activityError, supportingText = {
                Text(if (activityError) stringResource(R.string.ex_activity_error)
                    else stringResource(R.string.ex_counter, form.activity.trim().characters(), 60))
            },
        )
    }
    val timeError = (validate || form.minutes.isNotEmpty()) && !form.minutesValid
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = form.minutes, onValueChange = { change(form.copy(minutes = it)) },
            modifier = Modifier.fillMaxWidth().testTag("minutes"), singleLine = true, enabled = enabled,
            shape = MaterialTheme.shapes.medium, label = { Text(stringResource(R.string.ex_duration)) },
            trailingIcon = { DurationPicker(form.minutes, enabled) { change(form.copy(minutes = it)) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = timeError, supportingText = if (timeError) {{ Text(stringResource(R.string.ex_time_error)) }} else null,
        )
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (minutes in listOf(15, 30, 45, 60)) {
                FilterChip(
                    selected = form.minutes == minutes.toString(), enabled = enabled,
                    onClick = { change(form.copy(minutes = minutes.toString())) },
                    label = { Text(stringResource(R.string.ex_minutes, minutes)) },
                )
            }
        }
    }
    RecordNotesField(form.note, enabled) { change(form.copy(note = it)) }
}
