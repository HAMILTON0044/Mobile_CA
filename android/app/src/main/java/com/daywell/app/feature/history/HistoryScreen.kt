package com.daywell.app.feature.history

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.daywell.app.R
import com.daywell.app.core.model.RecordKind
import com.daywell.app.core.model.WellnessRecord
import com.daywell.app.core.recordToday
import com.daywell.app.data.repository.RecordFilter
import com.daywell.app.data.repository.RecordRepository
import com.daywell.app.navigation.LocalRecordApi
import com.daywell.app.ui.components.*
import java.time.LocalDate

/** @author D */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HistoryScreen(
    onRecord: (WellnessRecord) -> Unit, onExercise: () -> Unit,
    initialFilter: RecordFilter = RecordFilter(), onBack: (() -> Unit)? = null,
) {
    val api = LocalRecordApi.current
    val model = viewModel { HistoryViewModel(RecordRepository(api), initialFilter) }
    val state by model.state.collectAsStateWithLifecycle()
    val list = rememberLazyListState()
    val today = recordToday()
    val filter = state.filter
    val grouped = remember(state.items) { state.items.groupBy { it.recordDay } }
    var chooseRange by rememberSaveable { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.refresh() }
    fun applyFilter(next: RecordFilter) {
        if (next != filter) {
            list.requestScrollToItem(0)
            model.filter(next)
        }
    }
    if (chooseRange) {
        DateFilterDialog(filter, today, onDismiss = { chooseRange = false }) {
            chooseRange = false
            applyFilter(it)
        }
    }
    PullToRefreshBox(
        isRefreshing = state.loading && state.items.isNotEmpty(),
        onRefresh = model::refresh, modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            state = list, modifier = Modifier.widthIn(max = 560.dp).fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "filters") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onBack != null) IconButton(onClick = onBack) {
                            Icon(painterResource(R.drawable.ic_profile_back), stringResource(R.string.back))
                        }
                        Text(stringResource(R.string.history), Modifier.weight(1f),
                            style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                        TextButton(onClick = { chooseRange = true }) {
                            Icon(painterResource(R.drawable.ic_records_date), null, Modifier.size(18.dp))
                            Spacer(Modifier.width(7.dp))
                            Text(stringResource(if (filter.from == null) R.string.dw_dates else R.string.dw_date_range))
                        }
                    }
                    if (filter.from != null && filter.to != null) {
                        InputChip(
                            selected = true, onClick = { applyFilter(filter.copy(from = null, to = null)) },
                            label = { Text(stringResource(R.string.dw_range_label,
                                filter.from.format(fullRecordDate), filter.to.format(fullRecordDate))) },
                            trailingIcon = { Text("×", style = MaterialTheme.typography.titleMedium) },
                        )
                    }
                    val options = listOf(null to R.string.dw_all, RecordKind.SLEEP to R.string.sleep,
                        RecordKind.EXERCISE to R.string.exercise)
                    Row(Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        options.forEach { (kind, title) ->
                            FilterChip(
                                selected = filter.kind == kind,
                                onClick = { applyFilter(filter.copy(kind = kind)) },
                                label = { Text(stringResource(title)) },
                                shape = MaterialTheme.shapes.extraLarge,
                                leadingIcon = if (kind == null) null else {
                                    { Icon(painterResource(if (kind == RecordKind.SLEEP) R.drawable.ic_dock_moon
                                        else R.drawable.ic_dock_run), null, Modifier.size(17.dp)) }
                                },
                            )
                        }
                    }
                }
            }
            if (state.loading && state.items.isEmpty()) {
                item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            }
            if (state.failure == HistoryFailure.REFRESH) {
                item { RecordError(stringResource(R.string.dw_history_error), model::refresh) }
            }
            if (!state.loading && state.items.isEmpty() && state.failure != HistoryFailure.REFRESH) {
                item {
                    if (onBack != null && filter == RecordFilter(RecordKind.SLEEP) &&
                        state.failure != HistoryFailure.SLEEP_PENDING) {
                        RecordNotice(stringResource(R.string.sl_no_records), stringResource(R.string.sl_no_records_message),
                            stringResource(R.string.back), onBack)
                    } else if (filter == RecordFilter()) {
                        RecordNotice(stringResource(R.string.dw_no_records), stringResource(R.string.dw_start),
                            stringResource(R.string.dw_log), onExercise)
                    } else {
                        val sleepPending = state.failure == HistoryFailure.SLEEP_PENDING
                        RecordNotice(
                            stringResource(if (sleepPending) R.string.goals_sleep_pending else R.string.dw_no_matches),
                            stringResource(if (sleepPending) R.string.dw_sleep_unavailable else R.string.dw_try_filters),
                            stringResource(R.string.dw_reset),
                        ) { applyFilter(RecordFilter()) }
                    }
                }
            }
            grouped.forEach { (date, rows) ->
                item(key = date) {
                    Text(dayLabel(LocalDate.parse(date), today), modifier = Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                items(rows, key = { it.id }) { record ->
                    RecordCard(record, null) { onRecord(record) }
                }
            }
            if (state.nextCursor != null) {
                item(key = "more") {
                    when {
                        state.appending -> LinearProgressIndicator(Modifier.fillMaxWidth())
                        state.failure == HistoryFailure.MORE ->
                            RecordError(stringResource(R.string.dw_history_error), model::more)
                        else -> OutlinedButton(onClick = model::more, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.dw_load_more))
                        }
                    }
                }
            }
        }
    }
}
