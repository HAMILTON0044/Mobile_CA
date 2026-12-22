package com.daywell.app.feature.goals

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.daywell.app.R
import com.daywell.app.core.network.RecordApi
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

internal const val GOALS = "goals"

/** @author A, D */
@Composable
internal fun GoalsScreen(api: GoalsApi, records: RecordApi) {
    val model = viewModel { GoalsViewModel(api, records) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.refresh() }
    val editing = model.editing
    val targets = model.goals
    val week = model.week
    BackHandler(enabled = editing) { model.edit(false) }
    Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxWidth()
            .verticalScroll(key(editing) { rememberScrollState() }).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (editing) IconButton(onClick = { model.edit(false) }, enabled = !model.busy) {
                    Icon(painterResource(R.drawable.ic_profile_back), stringResource(R.string.back))
                }
                Text(stringResource(if (editing) R.string.goals_edit else R.string.goals_title),
                    Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            }
            if (editing && targets != null) {
                GoalsEditor(targets, model.busy, model.error, model::save)
            } else {
                if (model.busy && targets == null) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (targets != null) {
                    val edit = { model.edit(true) }
                    GoalPanel(true, targets.sleepMin, week?.sleep?.values?.last(), edit)
                    GoalPanel(false, targets.exerciseMin, week?.exercise?.values?.last(), edit)
                    Button(onClick = edit, enabled = !model.busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)) {
                        Text(stringResource(if (targets.sleepMin == null && targets.exerciseMin == null)
                            R.string.goals_setup else R.string.goals_edit))
                    }
                }
                if (model.error != null || model.weekFailed) {
                    Text(stringResource(model.error ?: R.string.goals_records_error), color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = model::refresh, enabled = !model.busy) { Text(stringResource(R.string.auth_retry)) }
                }
                if (week != null) {
                    WeekChart(week.sleep, true, week.average?.let {
                        stringResource(R.string.sl_average, goalLabel(it, true), week.nights)
                    } ?: stringResource(R.string.sl_no_week))
                    WeekChart(week.exercise, false, stringResource(R.string.goals_total,
                        goalLabel(week.exercise.values.sum(), false)))
                }
            }
        }
    }
}

/** @author A, D */
@Composable
private fun GoalPanel(sleep: Boolean, target: Int?, logged: Int?, edit: () -> Unit) {
    val bg = if (sleep) Color(0xff263767) else Color(0xffd9f3e6)
    val ink = if (sleep) Color.White else Color(0xff123f36)
    Surface(onClick = edit, color = bg, contentColor = ink, shape = RoundedCornerShape(24.dp)) {
        Box(Modifier.fillMaxWidth()) {
            Landscape(sleep, bg, Modifier.matchParentSize())
            Column(Modifier.fillMaxWidth(.73f).padding(start = 20.dp, top = 17.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Icon(painterResource(if (sleep) R.drawable.ic_dock_moon else R.drawable.ic_dock_run), null,
                        Modifier.size(20.dp))
                    Text(stringResource(if (sleep) R.string.sleep else R.string.exercise),
                        style = MaterialTheme.typography.titleMedium)
                }
                Text(goalLabel(target, sleep), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.headlineMedium)
                if (sleep && logged == 0) {
                    Text(stringResource(R.string.sl_none), style = MaterialTheme.typography.bodySmall)
                } else if (logged != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.goals_today, goalLabel(logged, sleep)), style = MaterialTheme.typography.bodyMedium)
                        if (target != null && target > 0) Text(stringResource(R.string.goals_percent, (logged * 100f / target).roundToInt()),
                            style = MaterialTheme.typography.labelLarge)
                    }
                    if (target != null && target > 0) {
                        LinearProgressIndicator(progress = { (logged.toFloat() / target).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp), color = ink, trackColor = ink.copy(.14f))
                    }
                }
            }
        }
    }
}

/** @author A, D */
@Composable
internal fun Landscape(night: Boolean, sky: Color, modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val r = minOf(w * .075f, h * .19f)
        val center = Offset(w * .83f, h * .33f)
        drawCircle(if (night) Color(0xffffe6a8) else Color(0xffffb447), r, center)
        if (night) {
            drawCircle(sky, r * .91f, center + Offset(r * .42f, -r * .32f))
            for ((x, y) in listOf(.65f to .27f, .72f to .49f, .94f to .16f, .74f to .13f, .91f to .55f)) {
                drawCircle(Color.White, 1.3.dp.toPx(), Offset(w*x,h*y))
            }
        }
        drawPath(Path().apply {
            moveTo(w*.54f,h)
            cubicTo(w*.69f,h*.96f,w*.74f,h*.49f,w*.87f,h*.66f)
            quadraticTo(w*.95f,h*.73f,w,h*.47f)
            lineTo(w,h)
            close()
        }, if (night) Color(0xff5266a8) else Color(0xff8ed1ae))
        drawPath(Path().apply {
            moveTo(w*.61f,h)
            cubicTo(w*.8f,h*.97f,w*.89f,h*.61f,w,h*.75f)
            lineTo(w,h)
            close()
        }, if (night) Color(0xff18264d) else Color(0xff318775))
    }
}

/** @author A, D */
@Composable
private fun WeekChart(week: Map<LocalDate, Int>, sleep: Boolean, summary: String) {
    val colors = MaterialTheme.colorScheme
    val peak = week.values.max().coerceAtLeast(1)
    Column(Modifier.fillMaxWidth().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(if (sleep) R.string.sl_week else R.string.goals_week), style = MaterialTheme.typography.titleLarge)
        Text(summary,
            style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
            week.forEach { (day, min) ->
                val today = day == week.keys.last()
                val description = if (sleep && min == 0) stringResource(R.string.sl_no_day, day.toString())
                    else stringResource(R.string.goals_day_minutes, day.format(DateTimeFormatter.ISO_DATE), min)
                Column(Modifier.weight(1f).semantics { contentDescription = description },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val shape = RoundedCornerShape(10.dp)
                    Box(Modifier.size(18.dp, 64.dp).background(colors.surfaceVariant, shape),
                        contentAlignment = Alignment.BottomCenter) {
                        if (min > 0) Box(Modifier.fillMaxWidth().fillMaxHeight(min.toFloat() / peak)
                            .background(if (sleep) colors.primary else colors.tertiary, shape))
                    }
                    if (sleep) Text(if (min == 0) stringResource(R.string.dw_missing)
                        else "%d:%02d".format(Locale.ENGLISH, min / 60, min % 60),
                        style = MaterialTheme.typography.labelSmall)
                    Text(day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (today) colors.primary else colors.onSurfaceVariant,
                        fontWeight = if (today) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
    }
}
