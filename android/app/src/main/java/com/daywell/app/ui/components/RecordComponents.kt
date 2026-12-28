package com.daywell.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.daywell.app.R
import com.daywell.app.core.model.RecordKind
import com.daywell.app.core.model.WellnessRecord
import com.daywell.app.feature.goals.goalLabel
import com.daywell.app.ui.theme.DayWellShapes
import com.daywell.app.ui.theme.DayWellSpacing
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
    DayWellCard(onClick, shape = DayWellShapes.record) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(DayWellSpacing.cardPadding)) {
            val stackTime = maxWidth < 76.dp + 192.dp * LocalDensity.current.fontScale
            val duration = goalLabel(record.durationMin, sleep)
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DayWellSpacing.cardGap),
            ) {
                Surface(
                    color = if (sleep) colors.secondaryContainer else colors.tertiaryContainer,
                    contentColor = if (sleep) colors.onSecondaryContainer else colors.onTertiaryContainer,
                    shape = CircleShape,
                ) {
                    Icon(
                        painterResource(if (sleep) R.drawable.ic_dock_moon else R.drawable.ic_dock_run),
                        null, Modifier.size(42.dp).padding(10.dp),
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(if (sleep) kind else record.activity?.ifBlank { kind } ?: kind,
                        style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(dateLabel ?: record.note?.takeIf { it.isNotBlank() } ?: kind,
                        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (stackTime) Text(duration, style = MaterialTheme.typography.labelLarge)
                }
                if (!stackTime) Text(duration, style = MaterialTheme.typography.labelLarge)
                Icon(painterResource(R.drawable.ic_dock_next), null, Modifier.size(16.dp), tint = colors.outline)
            }
        }
    }
}

/** @author D */
@Composable
internal fun RecordNotice(
    title: String, message: String, action: String, onAction: () -> Unit,
) {
    DayWellEmptyState(title, message) {
        DayWellButton(action, onAction, modifier = Modifier.padding(top = 4.dp))
    }
}
