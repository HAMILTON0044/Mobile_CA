package com.daywell.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.daywell.app.R
import com.daywell.app.core.recordToday
import java.time.LocalDate

/** @author C, D */
@Composable
internal fun RecordDateField(label: Int, day: LocalDate, enabled: Boolean, change: (LocalDate) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    if (picking) {
        RecordDayPicker(day, recordToday(), { picking = false }) {
            picking = false
            change(it)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
        DayWellDateButton(day.format(fullRecordDate), enabled, action = stringResource(R.string.ex_change_date)) {
            picking = true
        }
    }
}

/** @author D */
@Composable
internal fun RecordDetails(dayLabel: Int, day: LocalDate, note: String, activity: String? = null) {
    DayWellPanel {
        if (!activity.isNullOrBlank()) {
            Text(activity, style = MaterialTheme.typography.titleLarge)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(painterResource(R.drawable.ic_records_date), null, Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(stringResource(dayLabel), style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(day.format(fullRecordDate), style = MaterialTheme.typography.bodyLarge)
            }
        }
        if (note.isNotBlank()) {
            HorizontalDivider()
            Text(stringResource(R.string.sl_notes), style = MaterialTheme.typography.titleMedium)
            Text(note, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
