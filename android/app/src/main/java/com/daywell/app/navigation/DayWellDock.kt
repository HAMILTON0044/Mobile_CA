package com.daywell.app.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daywell.app.R
import com.daywell.app.feature.goals.GOALS
import com.daywell.app.feature.profile.PROFILE
import kotlin.math.abs
import kotlin.math.min

private data class Tab(val route: String, val icon: Int, val label: Int, val slot: Int)
private val tabs = listOf(
    Tab(Routes.HOME, R.drawable.ic_home, R.string.home, 0),
    Tab(Routes.HISTORY, R.drawable.ic_history, R.string.history, 1),
    Tab(GOALS, R.drawable.ic_goals, R.string.goals_tab, 3),
    Tab(PROFILE, R.drawable.ic_profile, R.string.profile_title, 4),
)

@Composable
internal fun DayWellDock(
    route: String?, select: (String) -> Unit, record: (String) -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    val current = tabs.find { it.route == route }
    val layer = rememberGraphicsLayer()
    val source = remember(layer) { DockBackdrop(layer) }
    val dark = MaterialTheme.colorScheme.surface.luminance() < .4f
    val height = 76.dp + 12.sp.toDpExtra()
    Box(Modifier.fillMaxSize()) {
        Scaffold(
            modifier = if (current != null) Modifier.dockSource(source, dark) else Modifier,
            bottomBar = {
                if (current != null) Spacer(Modifier.navigationBarsPadding().height(height + 12.dp))
            }, content = { content(it) }
        )
        if (current == null) return@Box
        var expanded by rememberSaveable { mutableStateOf(false) }
        BackHandler(enabled = expanded) { expanded = false }
        val reveal by animateFloatAsState(if (expanded) 1f else 0f,
            spring(dampingRatio = .77f, stiffness = 430f), label = "Quick log")
        var drag by remember { mutableStateOf<Float?>(null) }
        val target = drag ?: current.slot.toFloat()
        val position by animateFloatAsState(target, spring(.69f, if (drag == null) 460f else 1100f),
            label = "Glass slide")
        val dismiss = { expanded = false }
        if (expanded || reveal > .01f) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(.18f * reveal.coerceIn(0f,1f)))
                .clickable(remember { MutableInteractionSource() }, null,
                    onClickLabel = stringResource(R.string.profile_cancel), onClick = dismiss))
        }
        Column(Modifier.align(Alignment.BottomCenter).safeDrawingPadding()
            .widthIn(max = 540.dp).fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedVisibility(expanded,
                enter = fadeIn(tween(140)) + scaleIn(spring(.78f, 440f), .48f, TransformOrigin(.5f, 1f)),
                exit = fadeOut(tween(120)) + scaleOut(tween(155), .64f, TransformOrigin(.5f, 1f)),
                modifier = Modifier.weight(1f, fill = false)) {
                GlassSurface(source, RoundedCornerShape(30.dp), dark,
                    Modifier.fillMaxWidth().padding(bottom = 12.dp), panel = true) {
                    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)) {
                        Text(stringResource(R.string.dock_question), Modifier.padding(start = 8.dp, bottom = 6.dp),
                            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        RecordChoice(true) { dismiss(); record(Routes.SLEEP) }
                        HorizontalDivider(Modifier.padding(start = 68.dp), color = LocalContentColor.current.copy(.10f))
                        RecordChoice(false) { dismiss(); record(Routes.EXERCISE) }
                    }
                }
            }
            GlassSurface(source, CircleShape, dark, Modifier.fillMaxWidth().height(height), focus = (position + .5f) / 5f) {
                DockControls(current, dark, expanded, reveal, select, drag, position, { drag = it }) { expanded = !expanded }
            }
        }
    }
}

@Composable
private fun androidx.compose.ui.unit.TextUnit.toDpExtra() =
    with(androidx.compose.ui.platform.LocalDensity.current) { (toDp() - 12.dp).coerceAtLeast(0.dp) }

@Composable
private fun DockControls(
    current: Tab, dark: Boolean, expanded: Boolean, reveal: Float,
    select: (String) -> Unit, drag: Float?, position: Float, move: (Float?) -> Unit, toggle: () -> Unit,
) {
    val active = if (dark) Color(0xffa1d4ff) else Color(0xff1767b9)
    val ink = if (dark) Color(0xfff1f5ff) else Color(0xff202633)
    val navigate by rememberUpdatedState(select)
    val target = drag ?: current.slot.toFloat()
    val highlighted = tabs.minBy { abs(it.slot - target) }
    val lift by animateFloatAsState(if (drag == null) 0f else 1f, spring(.6f, 550f), label = "Lens lift")
    Box(Modifier.fillMaxSize().padding(6.dp).selectableGroup().pointerInput(expanded) {
        if (expanded) return@pointerInput
        fun slot(x: Float) = (x / size.width * 5 - .5f).coerceIn(0f, 4f)
        var lastSlot = 0f
        fun track(x: Float) {
            lastSlot = slot(x)
            move(lastSlot)
        }
        detectHorizontalDragGestures(
            onDragStart = { track(it.x) },
            onHorizontalDrag = { change, _ -> track(change.position.x) },
            onDragCancel = { move(null) },
            onDragEnd = {
                navigate(tabs.minBy { abs(it.slot - lastSlot) }.route)
                move(null)
            },
        )
    }) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(.2f).graphicsLayer {
            translationX = position * size.width
            val stretch = min(abs(position - target), 1f)
            scaleX = 1f + .18f * stretch + .08f * lift
            scaleY = 1f - .09f * stretch + .05f * lift
            alpha = (1f - .7f * reveal).coerceIn(0f, 1f)
        }.clip(CircleShape)
            .background(Brush.verticalGradient(
                0f to Color.White.copy(if (dark) .22f else .72f),
                .32f to active.copy(if (dark) .12f else .07f),
                .82f to active.copy(if (dark) .18f else .13f),
                1f to Color.White.copy(if (dark) .12f else .40f)))
            .border(1.dp, Brush.linearGradient(listOf(
                Color.White.copy(.96f), Color.White.copy(.48f), active.copy(.12f), Color.White.copy(.86f)
            )), CircleShape))
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            tabs.forEach { tab ->
                if (tab.slot == 3) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        AddOrb(expanded, reveal, ink, toggle)
                    }
                }
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val scale by animateFloatAsState(if (pressed) .87f else 1f,
                    spring(.52f, 620f), label = "Tab press")
                val tint by animateColorAsState(if (tab == highlighted && !expanded) active else ink,
                    tween(155), label = "Tab ink")
                Column(Modifier.weight(1f).fillMaxHeight().selectable(
                    selected = current == tab, interactionSource = interaction, indication = null, role = Role.Tab,
                    onClick = { if (expanded) toggle() else select(tab.route) })
                    .graphicsLayer { scaleX = scale; scaleY = scale; alpha = (1f - .26f * reveal).coerceIn(0f,1f) },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Icon(painterResource(tab.icon), null, Modifier.size(24.dp), tint = tint)
                    Spacer(Modifier.height(3.dp))
                    Text(stringResource(tab.label), color = tint, fontSize = 11.sp, lineHeight = 13.sp,
                        fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun AddOrb(expanded: Boolean, reveal: Float, ink: Color, toggle: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .83f else 1f, spring(.46f, 490f), label = "Add press")
    val white = Color.White
    val dark = ink.luminance() > .5f
    val rim = Brush.linearGradient(listOf(
        white.copy(.96f), white.copy(.35f), ink.copy(.10f), white.copy(.82f)
    ))
    Box(Modifier.size(54.dp).graphicsLayer { scaleX = scale; scaleY = scale }
        .clip(CircleShape)
        .background(Brush.verticalGradient(listOf(
            white.copy(if (dark) .18f else .58f), white.copy(if (dark) .05f else .12f),
            white.copy(if (dark) .10f else .34f))))
        .border(1.dp, rim, CircleShape)
        .clickable(source, null, role = Role.Button, onClick = toggle), contentAlignment = Alignment.Center) {
        Icon(painterResource(R.drawable.ic_dock_add),
            stringResource(if (expanded) R.string.profile_cancel else R.string.dock_add),
            Modifier.size(28.dp).graphicsLayer { rotationZ = 45f * reveal }, tint = ink)
    }
}

@Composable
private fun RecordChoice(sleep: Boolean, onClick: () -> Unit) {
    val tint = if (sleep) Color(0xff5b59db) else Color(0xff00866f)
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(44.dp).background(tint, CircleShape), contentAlignment = Alignment.Center) {
            Icon(painterResource(if (sleep) R.drawable.ic_dock_moon else R.drawable.ic_dock_run), null, tint = Color.White)
        }
        Column(Modifier.weight(1f)) {
            Text(stringResource(if (sleep) R.string.sleep else R.string.exercise),
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(stringResource(if (sleep) R.string.dock_sleep else R.string.dock_exercise),
                style = MaterialTheme.typography.bodyMedium, color = LocalContentColor.current.copy(.74f))
        }
        Icon(painterResource(R.drawable.ic_dock_next), null, Modifier.size(18.dp),
            tint = LocalContentColor.current.copy(.6f))
    }
}
