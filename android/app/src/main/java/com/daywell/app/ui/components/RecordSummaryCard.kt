package com.daywell.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.daywell.app.R
import com.daywell.app.feature.goals.Landscape
import com.daywell.app.feature.goals.goalLabel
import kotlin.math.roundToInt

/** Duration belongs to this entry. Progress may also include other workouts on the same day. @author D */
@Composable
internal fun RecordSummaryCard(
    sleep: Boolean, minutes: Int?, goal: Int?, loading: Boolean, enabled: Boolean,
    onGoals: (() -> Unit)?, onRetry: (() -> Unit)?, dayMinutes: Int? = minutes,
) {
    RecordLandscapePanel(sleep) {
        val ink = LocalContentColor.current
        val accent = if (sleep) Color(0xffffe6a8) else Color(0xff217965)
        Text(stringResource(if (sleep) R.string.sl_duration else R.string.ex_duration_title_card),
            style = MaterialTheme.typography.titleMedium)
        Text(if (minutes == null) stringResource(R.string.dw_missing) else goalLabel(minutes, sleep),
            style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) {
            when {
                onRetry != null -> TextButton(onClick = onRetry, contentPadding = PaddingValues(0.dp)) {
                    Text(stringResource(R.string.auth_retry), color = ink)
                }
                loading -> LinearProgressIndicator(Modifier.fillMaxWidth(), color = accent,
                    trackColor = ink.copy(alpha = .16f))
                goal == null || goal <= 0 -> {
                    if (onGoals == null) Text(stringResource(R.string.dw_no_goal))
                    else TextButton(onClick = onGoals, enabled = enabled, contentPadding = PaddingValues(0.dp)) {
                        Text(stringResource(R.string.goals_setup), color = ink)
                    }
                }
                else -> {
                    val progress = (dayMinutes ?: 0).toFloat() / goal
                    val label = when {
                        dayMinutes == null -> stringResource(R.string.dw_goal, goalLabel(goal, sleep))
                        sleep -> stringResource(R.string.sl_goal, goalLabel(goal, true), (progress * 100).roundToInt())
                        else -> stringResource(R.string.ex_day_progress, dayMinutes, goal)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(label, style = MaterialTheme.typography.bodyMedium)
                        LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(), color = accent, trackColor = ink.copy(alpha = .16f))
                    }
                }
            }
        }
    }
}

/** @author D */
@Composable
internal fun RecordLandscapePanel(sleep: Boolean, content: @Composable ColumnScope.() -> Unit) {
    val sky = if (sleep) Color(0xff263767) else Color(0xffd9f3e6)
    val ink = if (sleep) Color.White else Color(0xff123f36)
    Surface(color = sky, contentColor = ink, shape = RoundedCornerShape(24.dp)) {
        Box(Modifier.fillMaxWidth().heightIn(min = 152.dp), contentAlignment = Alignment.CenterStart) {
            Landscape(sleep, sky, Modifier.matchParentSize())
            Column(
                Modifier.fillMaxWidth(.70f).padding(start = 20.dp, top = 18.dp, bottom = 18.dp, end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                content = content,
            )
        }
    }
}
