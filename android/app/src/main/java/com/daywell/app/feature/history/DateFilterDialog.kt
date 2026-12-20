package com.daywell.app.feature.history

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.daywell.app.R
import com.daywell.app.data.repository.RecordFilter
import com.daywell.app.ui.components.fullRecordDate
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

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
        val picker = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = remember(today) {
                object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long) =
                        utcTimeMillis <= today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
                    override fun isSelectableYear(year: Int) = year <= today.year
                }
            },
        )
        DatePickerDialog(
            onDismissRequest = { pickingStart = null },
            confirmButton = {
                TextButton(onClick = {
                    val day = picker.selectedDateMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                    if (day != null) {
                        if (picking) start = day else end = day
                        pickingStart = null
                    }
                }, enabled = picker.selectedDateMillis != null) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { pickingStart = null }) { Text(stringResource(android.R.string.cancel)) }
            },
        ) { DatePicker(picker) }
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dw_date_range)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1 to R.string.dw_today, 7 to R.string.dw_week, 30 to R.string.dw_month).forEach { (days, label) ->
                        val first = today.minusDays(days - 1L)
                        FilterChip(selected = first == start && end == today,
                            onClick = { start = first; end = today }, label = { Text(stringResource(label)) })
                    }
                }
                listOf(true to R.string.dw_from, false to R.string.dw_to).forEach { (first, label) ->
                    OutlinedButton(onClick = { pickingStart = first }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(label))
                        Spacer(Modifier.weight(1f))
                        Text((if (first) start else end).format(fullRecordDate))
                    }
                }
                if (end < start) Text(stringResource(R.string.dw_invalid_dates), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(filter.copy(from = start, to = end)) }, enabled = end >= start) {
                Text(stringResource(R.string.dw_apply))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) } },
    )
}
