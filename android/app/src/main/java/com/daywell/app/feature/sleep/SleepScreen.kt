package com.daywell.app.feature.sleep

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.daywell.app.R
import com.daywell.app.core.recordToday
import com.daywell.app.feature.exercise.characters
import com.daywell.app.feature.goals.GoalsApi
import com.daywell.app.feature.goals.Landscape
import com.daywell.app.feature.goals.goalLabel
import com.daywell.app.navigation.LocalRecordApi
import com.daywell.app.ui.components.RecordDayPicker
import com.daywell.app.ui.components.fullRecordDate
import java.time.LocalDate
import kotlin.math.roundToInt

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
        AlertDialog(
            onDismissRequest = { prompt = null },
            title = { Text(stringResource(if (deleting) R.string.sl_delete_title else R.string.ex_discard_title)) },
            text = {
                Text(if (deleting) stringResource(R.string.sl_delete_message, goalLabel(form.duration, true),
                    form.day.format(fullRecordDate)) else stringResource(R.string.sl_discard))
            },
            confirmButton = {
                TextButton(onClick = {
                    prompt = null
                    when (action) {
                        Confirmation.DELETE -> vm.delete()
                        Confirmation.RELOAD -> vm.load()
                        Confirmation.DISCARD -> leave()
                    }
                }) {
                    Text(stringResource(if (deleting) R.string.ex_delete else R.string.ex_discard),
                        color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { prompt = null }) {
                    Text(stringResource(if (deleting) R.string.ex_cancel else R.string.ex_keep))
                }
            },
        )
    }

    val error = vm.error
    val enabled = !vm.busy && !vm.finished && error != R.string.sl_missing && error != R.string.ex_conflict
    Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxSize().padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = back, enabled = !vm.busy) {
                    Icon(painterResource(R.drawable.ic_profile_back), stringResource(R.string.back))
                }
                Spacer(Modifier.weight(1f))
                if (recordId == null) TextButton(onClick = { onHistory(null) }, enabled = !vm.busy) {
                    Icon(painterResource(R.drawable.ic_history), null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.history))
                }
            }
            val title = when {
                recordId == null -> R.string.sl_log
                vm.editing -> R.string.sl_edit
                else -> R.string.sl_details
            }
            Text(stringResource(title), style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            if (vm.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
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
            if (error != R.string.sl_missing && (vm.record != null || recordId == null)) {
                Column(
                    Modifier.fillMaxWidth().weight(1f).verticalScroll(key(vm.editing) { rememberScrollState() })
                        .padding(top = 6.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    SleepSummary(form.duration, vm, onGoals)
                    if (vm.editing) {
                        SleepFields(form, enabled, vm::change)
                        Button(
                            onClick = vm::save, enabled = enabled && form.valid && vm.dirty,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        ) { Text(stringResource(if (recordId == null) R.string.sl_save else R.string.ex_changes)) }
                        TextButton(onClick = back, enabled = !vm.busy, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.ex_cancel))
                        }
                    } else {
                        ListItem(
                            headlineContent = { Text(form.day.format(fullRecordDate)) },
                            overlineContent = { Text(stringResource(R.string.sl_date)) },
                            leadingContent = { Icon(painterResource(R.drawable.ic_records_date), null) },
                        )
                        if (form.note.isNotBlank()) {
                            Text(stringResource(R.string.sl_notes), style = MaterialTheme.typography.titleMedium)
                            Text(form.note)
                        }
                        Button(onClick = { vm.edit(true) }, enabled = enabled,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                            Text(stringResource(R.string.sl_edit))
                        }
                        OutlinedButton(onClick = { prompt = Confirmation.DELETE }, enabled = enabled,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)) {
                            Text(stringResource(R.string.ex_delete), color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

/** @author D */
@Composable
private fun SleepSummary(minutes: Int?, vm: SleepViewModel, onGoals: () -> Unit) {
    val sky = Color(0xff263767)
    val goal = vm.goals?.sleepMin?.takeIf { it > 0 }
    Surface(color = sky, contentColor = Color.White, shape = RoundedCornerShape(24.dp)) {
        Box(Modifier.fillMaxWidth()) {
            Landscape(true, sky, Modifier.matchParentSize())
            Column(Modifier.fillMaxWidth(.69f).padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.sl_duration), style = MaterialTheme.typography.titleMedium)
                Text(if (minutes == null) stringResource(R.string.dw_missing) else goalLabel(minutes, true),
                    style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                when {
                    vm.goalError -> TextButton(onClick = vm::refreshGoal) {
                        Text(stringResource(R.string.auth_retry), color = Color.White)
                    }
                    vm.goals == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
                    goal == null -> TextButton(onClick = onGoals, enabled = !vm.busy, contentPadding = PaddingValues(0.dp)) {
                        Text(stringResource(R.string.goals_setup), color = Color.White)
                    }
                    else -> {
                        val progress = (minutes ?: 0).toFloat() / goal
                        Text(if (minutes == null) stringResource(R.string.dw_goal, goalLabel(goal, true))
                            else stringResource(R.string.sl_goal, goalLabel(goal, true), (progress * 100).roundToInt()),
                            style = MaterialTheme.typography.bodyMedium)
                        LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(), color = Color(0xffffe6a8),
                            trackColor = Color.White.copy(alpha = .18f))
                    }
                }
            }
        }
    }
}

/** @author D */
@Composable
private fun SleepFields(form: SleepForm, enabled: Boolean, change: (SleepForm) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    if (picking) {
        RecordDayPicker(form.day, recordToday(), { picking = false }) {
            picking = false
            change(form.copy(day = it))
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.sl_date), style = MaterialTheme.typography.titleMedium)
        OutlinedButton(onClick = { picking = true }, enabled = enabled,
            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp), shape = MaterialTheme.shapes.medium) {
            Icon(painterResource(R.drawable.ic_records_date), null, Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(form.day.format(fullRecordDate))
            Spacer(Modifier.weight(1f))
            Text(stringResource(R.string.ex_change_date))
        }
    }
    val invalid = (form.hours.isNotEmpty() || form.minutes.isNotEmpty()) && form.duration == null
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val keyboard = KeyboardOptions(keyboardType = KeyboardType.Number)
            OutlinedTextField(form.hours, { change(form.copy(hours = it)) }, Modifier.weight(1f),
                label = { Text(stringResource(R.string.goals_hours)) }, keyboardOptions = keyboard,
                singleLine = true, enabled = enabled, isError = invalid)
            OutlinedTextField(form.minutes, { change(form.copy(minutes = it)) }, Modifier.weight(1f),
                label = { Text(stringResource(R.string.goals_minutes)) }, keyboardOptions = keyboard,
                singleLine = true, enabled = enabled, isError = invalid)
        }
        if (invalid) Text(stringResource(R.string.goals_sleep_error), color = MaterialTheme.colorScheme.error)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(420, 450, 480).forEach { length ->
                FilterChip(selected = form.duration == length, enabled = enabled,
                    onClick = { change(form.copy(hours = (length / 60).toString(), minutes = (length % 60).toString())) },
                    label = { Text(goalLabel(length, true)) })
            }
        }
    }
    val count = form.note.characters()
    OutlinedTextField(form.note, { change(form.copy(note = it)) }, Modifier.fillMaxWidth(),
        enabled = enabled, minLines = 2, maxLines = 5, isError = count > 300,
        label = { Text(stringResource(R.string.ex_note)) },
        supportingText = { Text(stringResource(R.string.ex_counter, count, 300)) })
}
