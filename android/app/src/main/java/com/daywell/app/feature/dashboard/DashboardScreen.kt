package com.daywell.app.feature.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.daywell.app.R
import com.daywell.app.core.model.WellnessRecord
import com.daywell.app.core.network.SessionApis
import com.daywell.app.data.repository.RecordRepository
import com.daywell.app.feature.chat.ChatEntry
import com.daywell.app.feature.goals.goalLabel
import com.daywell.app.feature.profile.ProfileAvatar
import com.daywell.app.ui.components.*
import com.daywell.app.ui.theme.DayWellColors
import com.daywell.app.ui.theme.DayWellShapes
import com.daywell.app.ui.theme.DayWellSpacing
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** @author D */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DashboardScreen(
    apis: SessionApis,
    onSleep: () -> Unit,
    onExercise: () -> Unit,
    onReturnToLogin: () -> Unit,
    onProfile: () -> Unit,
    onGoals: () -> Unit,
    onHistory: () -> Unit,
    onChat: () -> Unit,
    onRecord: (WellnessRecord) -> Unit,
) {
    val model = viewModel { DashboardViewModel(RecordRepository(apis.records), apis.goals, apis.profile) }
    val state by model.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.refresh() }

    PullToRefreshBox(
        isRefreshing = state.loading && state.recent != null,
        onRefresh = model::refresh, modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier.widthIn(max = DayWellSpacing.maxContentWidth).fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = DayWellSpacing.screenHorizontal)
                .padding(top = DayWellSpacing.screenTop, bottom = DayWellSpacing.screenBottom),
        ) {
            DashboardHeader(state, onProfile, onReturnToLogin)
            Spacer(Modifier.height(DayWellSpacing.sectionGap))
            SectionTitle(stringResource(R.string.dw_overview), stringResource(R.string.goals_title), onGoals)
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val minCardWidth = 36.dp + 130.dp * LocalDensity.current.fontScale
                if (maxWidth >= minCardWidth * 2 + DayWellSpacing.cardGap) {
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(DayWellSpacing.cardGap)) {
                        SummaryPanel(true, state.today?.sleepMin, state.goals?.sleepMin, onSleep, Modifier.weight(1f))
                        SummaryPanel(false, state.today?.exerciseMin, state.goals?.exerciseMin, onExercise, Modifier.weight(1f))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(DayWellSpacing.cardGap)) {
                        SummaryPanel(true, state.today?.sleepMin, state.goals?.sleepMin, onSleep, Modifier.fillMaxWidth())
                        SummaryPanel(false, state.today?.exerciseMin, state.goals?.exerciseMin, onExercise, Modifier.fillMaxWidth())
                    }
                }
            }
            Spacer(Modifier.height(DayWellSpacing.cardGap))
            ChatEntry(onChat)
            if (state.failed && !state.loading) {
                Spacer(Modifier.height(DayWellSpacing.cardGap))
                DayWellRetry(stringResource(R.string.dw_refresh_error), model::refresh)
            }
            Spacer(Modifier.height(DayWellSpacing.sectionGap))
            SectionTitle(stringResource(R.string.dw_recent), stringResource(R.string.dw_view_all), onHistory)
            val recent = state.recent
            when {
                recent == null && state.loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
                recent == null -> Unit
                recent.isEmpty() -> RecordNotice(
                    stringResource(R.string.dw_no_records), stringResource(R.string.dw_start),
                    stringResource(R.string.dw_log), onExercise,
                )
                else -> Column(verticalArrangement = Arrangement.spacedBy(DayWellSpacing.cardGap)) {
                    recent.forEach { item ->
                        RecordCard(item, dayLabel(LocalDate.parse(item.recordDay), state.date)) { onRecord(item) }
                    }
                }
            }
        }
    }
}

/** @author D */
@Composable
private fun DashboardHeader(state: DashboardState, onProfile: () -> Unit, onLogout: () -> Unit) {
    val greeting = stringResource(when (ZonedDateTime.now(ZoneId.of("Asia/Singapore")).hour) {
        in 5..11 -> R.string.dw_morning
        in 12..17 -> R.string.dw_afternoon
        else -> R.string.dw_evening
    })
    val name = state.profile?.displayName?.trim()?.takeIf { it.isNotEmpty() }
    val label = stringResource(R.string.dw_account)
    var expanded by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DayWellSpacing.compact)) {
            Text(state.date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH)),
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(if (name == null) greeting else stringResource(R.string.dw_greeting, greeting, name),
                style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Box {
            IconButton(onClick = { expanded = true }, modifier = Modifier.semantics { contentDescription = label }) {
                ProfileAvatar(state.profile?.avatar ?: "dawn", Modifier.size(44.dp))
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                DropdownMenuItem(text = { Text(stringResource(R.string.profile_title)) },
                    onClick = { expanded = false; onProfile() })
                DropdownMenuItem(text = { Text(stringResource(R.string.back_to_login)) },
                    onClick = { expanded = false; onLogout() })
            }
        }
    }
}

/** @author D */
@Composable
private fun SectionTitle(title: String, action: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = DayWellSpacing.compact), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold)
        DayWellTextButton(action, onClick)
    }
}

/** @author D */
@Composable
private fun SummaryPanel(sleep: Boolean, minutes: Int?, target: Int?, onClick: () -> Unit, modifier: Modifier) {
    val sky = if (sleep) DayWellColors.Night else DayWellColors.Mint
    val ink = if (sleep) Color.White else DayWellColors.Pine
    Surface(
        onClick = onClick, color = sky, contentColor = ink,
        modifier = modifier.fillMaxHeight(), shape = DayWellShapes.landscape,
    ) {
        Column {
            Column(Modifier.padding(horizontal = DayWellSpacing.cardPadding).padding(top = DayWellSpacing.cardPadding)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(if (sleep) R.string.sleep else R.string.exercise),
                        Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Surface(color = ink.copy(.12f), contentColor = ink, shape = CircleShape) {
                        Icon(painterResource(R.drawable.ic_dock_add),
                            stringResource(if (sleep) R.string.sl_log else R.string.ex_add),
                            Modifier.size(26.dp).padding(5.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(if (minutes == null) stringResource(R.string.dw_missing) else goalLabel(minutes, sleep),
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(DayWellSpacing.compact))
                Text(when {
                    target != null -> stringResource(R.string.dw_goal, goalLabel(target, sleep))
                    sleep && minutes == null -> stringResource(R.string.dw_no_sleep)
                    else -> stringResource(R.string.dw_no_goal)
                }, style = MaterialTheme.typography.bodySmall)
                if (target != null && target > 0 && minutes != null) {
                    LinearProgressIndicator(progress = { (minutes.toFloat() / target).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        color = ink, trackColor = ink.copy(.15f))
                }
            }
            Spacer(Modifier.weight(1f))
            CardHills(sleep, sky)
        }
    }
}

/** Two small landscape illustrations echo the goal cards. @author D */
@Composable
private fun CardHills(night: Boolean, sky: Color) {
    Canvas(Modifier.fillMaxWidth().height(78.dp)) {
        val w = size.width
        val h = size.height
        val center = Offset(w * .72f, h * .37f)
        val radius = minOf(w * .105f, h * .22f)
        drawCircle(if (night) DayWellColors.Moon else DayWellColors.Sunrise, radius, center)
        if (night) {
            drawCircle(sky, radius * .93f, center + Offset(radius * .46f, -radius * .3f))
            for ((x,y) in listOf(.15f to .32f, .45f to .17f, .91f to .28f, .53f to .44f, .33f to .38f)) {
                drawCircle(Color.White, 1.1.dp.toPx(), Offset(w*x,h*y))
            }
        }
        drawPath(Path().apply {
            moveTo(0f, .49f*h)
            cubicTo(.26f*w, .25f*h, .35f*w, .89f*h, .64f*w, .55f*h)
            quadraticTo(.85f*w, .32f*h, w, .48f*h)
            lineTo(w, h); lineTo(0f, h); close()
        }, if (night) Color(0xff596cb0) else Color(0xff8ed1ae))
        drawPath(Path().apply {
            moveTo(0f, .65f*h)
            cubicTo(.34f*w, .32f*h, .5f*w, .96f*h, w, .6f*h)
            lineTo(w,h); lineTo(0f,h); close()
        }, if (night) Color(0xff374b87) else Color(0xff50ad91))
        drawPath(Path().apply {
            moveTo(0f, .75f*h)
            cubicTo(.32f*w, h, .6f*w, .55f*h, w, .83f*h)
            lineTo(w,h); lineTo(0f,h); close()
        }, if (night) Color(0xff18264d) else Color(0xff217a69))
    }
}
