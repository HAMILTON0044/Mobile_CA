package com.daywell.app.feature.sleep

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.daywell.app.R
import com.daywell.app.feature.goals.GoalsApi
import com.daywell.app.feature.goals.goalLabel
import com.daywell.app.navigation.LocalRecordApi
import com.daywell.app.ui.components.*
import java.time.LocalDate

/** @author D */
private enum class Confirmation { DISCARD, RELOAD, DELETE }

/** @author D */
@Composable
internal fun SleepScreen(
    recordId: Long?, goals: GoalsApi, onBack: () -> Unit,
    onHistory: (LocalDate?) -> Unit, onGoals: () -> Unit,
) {
    val api = LocalRecordApi.current
    val vm = viewModel { SleepViewModel(api, goals, recordId) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshGoal() }
    LaunchedEffect(vm.finished) { if (vm.finished) onBack() }
    val form = vm.form
    var prompt by rememberSaveable { mutableStateOf<Confirmation?>(null) }
    val leave: () -> Unit = {
        if (recordId != null && vm.editing) vm.edit(false) else onBack()
    }
    val back: () -> Unit = {
        if (!vm.busy && !vm.finished) {
            if (vm.dirty) prompt = Confirmation.DISCARD else leave()
        }
    }
    BackHandler(onBack = back)
    prompt?.let { action ->
        val deleting = action == Confirmation.DELETE
        RecordConfirmation(
            deleting = deleting,
            title = if (deleting) R.string.sl_delete_title else R.string.ex_discard_title,
            message = if (deleting) stringResource(R.string.sl_delete_message, goalLabel(form.duration, true),
                form.day.format(fullRecordDate)) else stringResource(R.string.sl_discard),
            onDismiss = { prompt = null },
            onConfirm = {
                prompt = null
                when (action) {
                    Confirmation.DELETE -> vm.delete()
                    Confirmation.RELOAD -> vm.load()
                    Confirmation.DISCARD -> leave()
                }
            },
        )
    }

    val error = vm.error
    val enabled = !vm.busy && !vm.finished && error != R.string.sl_missing && error != R.string.ex_conflict
    RecordEditorLayout(
        title = when {
            recordId == null -> R.string.sl_log
            vm.editing -> R.string.sl_edit
            else -> R.string.sl_details
        },
        editing = vm.editing, busy = vm.busy, onBack = back,
        onHistory = if (recordId == null) ({ onHistory(null) }) else null,
        status = {
            if (error != null) {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.medium) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text(stringResource(error))
                        when {
                            error == R.string.sl_duplicate || error == R.string.sl_request_conflict ->
                                TextButton(onClick = { onHistory(form.day) }) { Text(stringResource(R.string.sl_existing)) }
                            error == R.string.sl_missing ->
                                TextButton(onClick = onBack) { Text(stringResource(R.string.ex_return)) }
                            error == R.string.ex_conflict || (recordId != null && vm.record == null) ->
                                TextButton(onClick = { if (vm.dirty) prompt = Confirmation.RELOAD else vm.load() }) {
                                    Text(stringResource(R.string.ex_reload))
                                }
                        }
                    }
                }
            }
        },
    ) {
        if (error != R.string.sl_missing && (vm.record != null || recordId == null)) {
            RecordSummaryCard(
                sleep = true, minutes = form.duration, goal = vm.goals?.sleepMin,
                loading = vm.goals == null, enabled = !vm.busy, onGoals = onGoals,
                onRetry = if (vm.goalError) vm::refreshGoal else null,
            )
            if (vm.editing) {
                SleepFields(form, enabled, vm::change)
                RecordEditActions(
                    saveLabel = if (recordId == null) R.string.sl_save else R.string.ex_changes,
                    canSave = enabled && form.valid && vm.dirty, canCancel = !vm.busy,
                    onSave = vm::save, onCancel = back,
                )
            } else {
                RecordDetails(R.string.sl_date, form.day, form.note)
                RecordDetailActions(R.string.sl_edit, enabled, { vm.edit(true) }, { prompt = Confirmation.DELETE })
            }
        }
    }
}

/** @author D */
@Composable
private fun SleepFields(form: SleepForm, enabled: Boolean, change: (SleepForm) -> Unit) {
    RecordDateField(R.string.sl_date, form.day, enabled) { change(form.copy(day = it)) }
    val invalid = (form.hours.isNotEmpty() || form.minutes.isNotEmpty()) && form.duration == null
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val keyboard = KeyboardOptions(keyboardType = KeyboardType.Number)
            OutlinedTextField(form.hours, { change(form.copy(hours = it)) }, Modifier.weight(1f),
                label = { Text(stringResource(R.string.goals_hours)) }, keyboardOptions = keyboard,
                singleLine = true, enabled = enabled, isError = invalid, shape = MaterialTheme.shapes.medium)
            OutlinedTextField(form.minutes, { change(form.copy(minutes = it)) }, Modifier.weight(1f),
                label = { Text(stringResource(R.string.goals_minutes)) }, keyboardOptions = keyboard,
                singleLine = true, enabled = enabled, isError = invalid, shape = MaterialTheme.shapes.medium)
        }
        if (invalid) Text(stringResource(R.string.goals_sleep_error), color = MaterialTheme.colorScheme.error)
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(420, 450, 480).forEach { length ->
                FilterChip(selected = form.duration == length, enabled = enabled,
                    onClick = { change(form.copy(hours = (length / 60).toString(), minutes = (length % 60).toString())) },
                    label = { Text(goalLabel(length, true)) })
            }
        }
    }
    RecordNotesField(form.note, enabled) { change(form.copy(note = it)) }
}
