package com.daywell.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.daywell.app.R
import com.daywell.app.core.model.RecordKind
import com.daywell.app.core.model.WellnessRecord
import com.daywell.app.feature.goals.goalLabel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val fullRecordDate: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

/** @author D */
@Composable
internal fun dayLabel(day: LocalDate, today: LocalDate): String = when (day) {
    today -> stringResource(R.string.dw_today)
    today.minusDays(1) -> stringResource(R.string.dw_yesterday)
    else -> day.format(fullRecordDate)
}

/** @author D */
@Composable
internal fun RecordCard(record: WellnessRecord, dateLabel: String?, onClick: () -> Unit) {
    val sleep = record.kind == RecordKind.SLEEP
    val colors = MaterialTheme.colorScheme
    val kind = stringResource(if (sleep) R.string.sleep else R.string.exercise)
    Surface(
        onClick = onClick, shape = RoundedCornerShape(20.dp),
        color = colors.surfaceContainerLow, modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                color = if (sleep) Color(0xffe3e7ff) else Color(0xffd9f3e6),
                contentColor = if (sleep) Color(0xff354a91) else Color(0xff14634e),
                shape = CircleShape,
            ) {
                Icon(
                    painterResource(if (sleep) R.drawable.ic_dock_moon else R.drawable.ic_dock_run),
                    null, Modifier.size(42.dp).padding(10.dp),
                )
            }
            Column(Modifier.weight(1f)) {
                Text(if (sleep) kind else record.activity?.ifBlank { kind } ?: kind,
                    style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(dateLabel ?: record.note?.takeIf { it.isNotBlank() } ?: kind,
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(goalLabel(record.durationMin, sleep), style = MaterialTheme.typography.labelLarge)
            Icon(painterResource(R.drawable.ic_dock_next), null, Modifier.size(16.dp), tint = colors.outline)
        }
    }
}

/** @author D */
@Composable
internal fun RecordNotice(
    title: String, message: String, action: String, onAction: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(shape = CircleShape, color = colors.secondaryContainer) {
            Icon(painterResource(R.drawable.ic_records_date), null, Modifier.size(50.dp).padding(13.dp))
        }
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(message, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center)
        FilledTonalButton(onClick = onAction, modifier = Modifier.padding(top = 4.dp)) { Text(action) }
    }
}

/** @author D */
@Composable
internal fun RecordError(message: String, retry: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(message, Modifier.weight(1f), color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium)
        TextButton(onClick = retry) { Text(stringResource(R.string.auth_retry)) }
    }
}
