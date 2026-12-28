package com.daywell.app.feature.history

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.daywell.app.R
import com.daywell.app.data.repository.RecordFilter
import com.daywell.app.ui.components.*
import java.time.LocalDate

/** Material date pickers encode a calendar day at midnight UTC, regardless of device zone. @author D */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DateFilterDialog(
    filter: RecordFilter,
    today: LocalDate,
    onDismiss: () -> Unit,
    onApply: (RecordFilter) -> Unit,
) {
    var start by rememberSaveable { mutableStateOf(filter.from ?: today.minusDays(6)) }
    var end by rememberSaveable { mutableStateOf(filter.to ?: today) }
    var pickingStart by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val picking = pickingStart
    if (picking != null) {
        val date = if (picking) start else end
        RecordDayPicker(date, today, onDismiss = { pickingStart = null }) { day ->
            if (picking) start = day else end = day
            pickingStart = null
        }
        return
    }

    DayWellDialog(
        title = R.string.dw_date_range, confirm = R.string.dw_apply, cancel = android.R.string.cancel,
        onDismiss = onDismiss, canConfirm = end >= start,
        onConfirm = { onApply(filter.copy(from = start, to = end)) },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1 to R.string.dw_today, 7 to R.string.dw_week, 30 to R.string.dw_month).forEach { (days, label) ->
                    val first = today.minusDays(days - 1L)
                    DayWellFilterChip(selected = first == start && end == today,
                        onClick = { start = first; end = today }, label = { Text(stringResource(label)) })
                }
            }
            listOf(true to R.string.dw_from, false to R.string.dw_to).forEach { (first, label) ->
                DayWellDateButton((if (first) start else end).format(fullRecordDate), prefix = stringResource(label)) {
                    pickingStart = first
                }
            }
            if (end < start) Text(stringResource(R.string.dw_invalid_dates), color = MaterialTheme.colorScheme.error)
        }
    }
}
