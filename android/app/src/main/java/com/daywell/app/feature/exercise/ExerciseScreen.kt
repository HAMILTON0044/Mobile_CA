package com.daywell.app.feature.exercise

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.daywell.app.R
import com.daywell.app.core.model.WellnessRecord
import com.daywell.app.core.network.RecordApi
import com.daywell.app.core.recordToday
import com.daywell.app.navigation.LocalRecordApi
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** @author D (original navigation entry), C (exercise implementation). */
@Composable
fun ExerciseScreen(onBack: () -> Unit) {
    ExerciseNavigation(onBack)
}

/** @author C. A caller with an existing record can open its details by ID. */
@Composable
fun ExerciseScreen(
    onBack: () -> Unit,
    recordId: Long?,
    onSaved: () -> Unit = onBack,
    api: RecordApi = LocalRecordApi.current,
    onHistory: (() -> Unit)? = null,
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
        AlertDialog(
            onDismissRequest = { discard = null },
            title = { Text(stringResource(R.string.ex_discard_title)) },
            text = { Text(stringResource(R.string.ex_discard_body)) },
            confirmButton = {
                TextButton(onClick = {
                    val destination = discard
                    discard = null
                    when (destination) {
                        "history" -> onHistory?.invoke()
                        "reload" -> vm.load()
                        else -> leave()
                    }
                }) { Text(stringResource(R.string.ex_discard), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                Button(onClick = { discard = null }) { Text(stringResource(R.string.ex_keep)) }
            }
        )
    }
    BackHandler { back() }
    LaunchedEffect(state.saved) {
        if (state.saved) {
            Toast.makeText(context, if (state.editing) R.string.ex_saved else R.string.ex_removed, Toast.LENGTH_SHORT).show()
            onSaved()
        }
    }

    Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = back, enabled = !state.busy) { Text(stringResource(R.string.back)) }
            Spacer(Modifier.weight(1f))
            if (onHistory != null) {
                TextButton(onClick = {
                    if (vm.hasChanges()) discard = "history" else onHistory()
                }, enabled = !state.busy) { Text(stringResource(R.string.ex_history)) }
            }
        }
        val title = when {
            recordId == null -> R.string.ex_add
            state.editing -> R.string.ex_edit_title
            else -> R.string.ex_detail
        }
        Text(stringResource(title), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))
        if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        val problem = state.problem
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
        if (problem != Problem.MISSING && !state.saved) {
            Column(
                Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val enabled = !state.busy && problem != Problem.CONFLICT
                if (state.editing) {
                    ExerciseFields(state.form, state.validate, enabled, vm::change)
                    Button(onClick = vm::save, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text(stringResource(if (recordId == null) R.string.ex_save else R.string.ex_changes))
                    }
                    OutlinedButton(onClick = back, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.ex_cancel))
                    }
                } else {
                    state.record?.let { record ->
                        ExerciseDetails(record)
                        Button(onClick = vm::edit, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                            Text(stringResource(R.string.ex_edit))
                        }
                        TextButton(onClick = { confirm = true }, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.ex_delete), color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
    val record = state.record
    if (confirm && record != null) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text(stringResource(R.string.ex_prompt)) },
            text = { Text(stringResource(R.string.ex_confirm, record.activity.orEmpty(), record.durationMin, record.recordDay)) },
            confirmButton = {
                Button(
                    onClick = { confirm = false; vm.delete() },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirmDelete")
                ) { Text(stringResource(R.string.ex_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirm = false }) { Text(stringResource(R.string.ex_cancel)) }
            }
        )
    }
}

/** @author C */
@Composable
private fun ExerciseFields(form: ExerciseForm, validate: Boolean, enabled: Boolean, change: (ExerciseForm) -> Unit) {
    val context = LocalContext.current
    val day = form.day
    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.large) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.ex_when), style = MaterialTheme.typography.labelMedium)
                Text(day.format(DateTimeFormatter.ofPattern("EEE, d MMM uuuu", Locale.ENGLISH)),
                    style = MaterialTheme.typography.titleMedium)
            }
            TextButton(enabled = enabled, onClick = {
                DatePickerDialog(context, { _, year, month, date ->
                    change(form.copy(day = LocalDate.of(year, month + 1, date)))
                }, day.year, day.monthValue - 1, day.dayOfMonth).apply {
                    datePicker.maxDate = recordToday().atStartOfDay(java.time.ZoneId.systemDefault())
                        .toInstant().toEpochMilli()
                }.show()
            }) { Text(stringResource(R.string.ex_change_date)) }
        }
    }
    if (day.isAfter(recordToday())) {
        Text(stringResource(R.string.ex_future), color = MaterialTheme.colorScheme.error)
    }
    val activityError = (validate || form.activity.isNotEmpty()) && !form.activityValid
    Text(stringResource(R.string.ex_activity), style = MaterialTheme.typography.titleMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
        isError = activityError, supportingText = {
            Text(if (activityError) stringResource(R.string.ex_activity_error)
                else stringResource(R.string.ex_counter, form.activity.trim().characters(), 60))
        }
    )
    val timeError = (validate || form.minutes.isNotEmpty()) && !form.minutesValid
    OutlinedTextField(
        value = form.minutes, onValueChange = { change(form.copy(minutes = it)) },
        modifier = Modifier.fillMaxWidth().testTag("minutes"), singleLine = true, enabled = enabled,
        label = { Text(stringResource(R.string.ex_duration)) },
        trailingIcon = { DurationPicker(form.minutes, enabled) { change(form.copy(minutes = it)) } },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        isError = timeError, supportingText = if (timeError) {{ Text(stringResource(R.string.ex_time_error)) }} else null
    )
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (minutes in listOf(15, 30, 45, 60)) {
            FilterChip(
                selected = form.minutes == minutes.toString(), enabled = enabled,
                onClick = { change(form.copy(minutes = minutes.toString())) },
                label = { Text(stringResource(R.string.ex_minutes, minutes)) }
            )
        }
    }
    OutlinedTextField(
        value = form.note, onValueChange = { change(form.copy(note = it)) },
        label = { Text(stringResource(R.string.ex_note)) },
        modifier = Modifier.fillMaxWidth().testTag("note"), minLines = 2, maxLines = 5, enabled = enabled,
        isError = !form.noteValid, supportingText = {
            Text(if (!form.noteValid) stringResource(R.string.ex_note_error)
                else stringResource(R.string.ex_counter, form.note.characters(), 300))
        }
    )
}

/** @author C */
@Composable
private fun ExerciseDetails(record: WellnessRecord) {
    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(record.recordDay, style = MaterialTheme.typography.labelLarge)
            Text(record.activity.orEmpty(), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.ex_minutes, record.durationMin), style = MaterialTheme.typography.displaySmall)
        }
    }
    if (!record.note.isNullOrBlank()) {
        Text(record.note, style = MaterialTheme.typography.bodyLarge)
    }
}
