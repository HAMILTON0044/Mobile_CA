package com.daywell.app.feature.chat

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

import androidx.lifecycle.viewmodel.compose.viewModel
import com.daywell.app.R
import com.daywell.app.ui.components.*
import com.daywell.app.ui.theme.DayWellColors
import com.daywell.app.ui.theme.DayWellColors.Mint
import com.daywell.app.ui.theme.DayWellColors.Night
import com.daywell.app.ui.theme.DayWellColors.Pine
import com.daywell.app.ui.theme.DayWellShapes
import com.daywell.app.ui.theme.DayWellSpacing

/** @author lycalyc */
@Composable
internal fun ChatEntry(onClick: () -> Unit) {
    Surface(onClick = onClick, shape = DayWellShapes.landscape,
        color = Night, contentColor = Color.White) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Dawn(Modifier.size(46.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.chat_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.chat_subtitle), color = Mint, style = MaterialTheme.typography.bodyMedium)
            }
            Icon(painterResource(R.drawable.ic_dock_next), null)
        }
    }
}

/** A sunrise over the two ridges from the dashboard palette. @author lycalyc */
@Composable
private fun Dawn(modifier: Modifier) {
    Surface(modifier, shape = CircleShape, color = Mint) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            drawCircle(DayWellColors.Sunrise, w * .18f, Offset(w * .62f, w * .35f))
            drawPath(Path().apply {
                moveTo(0f, .44f*w)
                cubicTo(.4f*w, .28f*w, .5f*w, .84f*w, w, .58f*w)
                lineTo(w,w); lineTo(0f,w); close()
            }, Color(0xff50ad91))
            drawPath(Path().apply {
                moveTo(0f, .8f*w)
                cubicTo(.5f*w, .88f*w, .62f*w, .43f*w, w, .48f*w)
                lineTo(w,w); lineTo(0f,w); close()
            }, Color(0xff217a69))
        }
    }
}

/** @author lycalyc */
@Composable
internal fun ChatScreen(api: ChatApi, onBack: () -> Unit) {
    val model = viewModel { ChatViewModel(api) }
    val list = rememberLazyListState()
    val count = model.turns.size
    LaunchedEffect(count, model.active?.sessionId) {
        if (count > 0) list.scrollToItem(0)
    }
    BoxWithConstraints(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        val compactActions = maxWidth < 208.dp + 170.dp * LocalDensity.current.fontScale
        val short = maxHeight < 380.dp
        Column(Modifier.widthIn(max = DayWellSpacing.maxContentWidth).fillMaxSize().padding(horizontal = DayWellSpacing.chatHorizontal)) {
            DayWellTopBar(R.string.chat_title, onBack, compact = true) { ChatActions(model, compactActions) }
            if (model.historyError) {
                TextButton(onClick = model::reload) { Text(stringResource(R.string.chat_reload)) }
            } else if (model.busy && model.turns.lastOrNull()?.request == null) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = list, reverseLayout = true,
                contentPadding = PaddingValues(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) {
                if (count == 0 && !model.busy && !model.historyError) item { Welcome(model::edit) }
                items(count) { index ->
                    val position = count - index - 1
                    val turn = model.turns[position]
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(Modifier.align(Alignment.End).padding(start = 40.dp),
                            shape = RoundedCornerShape(20.dp,20.dp,4.dp,20.dp),
                            color = Night, contentColor = Color.White) {
                            Text(turn.question, Modifier.padding(14.dp))
                        }
                        Surface(Modifier.padding(end = 40.dp), color = Mint, contentColor = Pine,
                            shape = RoundedCornerShape(20.dp,20.dp,20.dp,4.dp)) {
                            Column(Modifier.padding(14.dp)) {
                                Text(turn.answer ?: stringResource(turn.error ?: R.string.chat_wait))
                                if (turn.error != null && !model.historyError) {
                                    TextButton(onClick = { model.retry(position) }, enabled = !model.busy,
                                        colors = ButtonDefaults.textButtonColors(contentColor = Pine)) {
                                        Text(stringResource(R.string.chat_retry))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Text(stringResource(R.string.chat_privacy), Modifier.padding(bottom = DayWellSpacing.iconGap),
                style = if (short) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextField(readOnly = model.busy || model.historyError, value = model.draft, onValueChange = model::edit,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).testTag("chat_input"),
                placeholder = { Text(stringResource(R.string.chat_hint)) },
                shape = DayWellShapes.dialog, maxLines = if (short) 2 else 4,
                colors = TextFieldDefaults.colors(focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { model.send() }),
                trailingIcon = {
                    FilledIconButton(onClick = model::send, enabled = !model.busy && !model.historyError && model.draft.isNotBlank(),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = DayWellColors.Chat, contentColor = Color.White)) {
                        val ink = LocalContentColor.current
                        Canvas(Modifier.size(22.dp), contentDescription = stringResource(R.string.chat_send)) {
                            val top = Offset(center.x, size.height * .16f)
                            for (end in listOf(Offset(center.x, size.height * .86f),
                                Offset(size.width * .22f, center.y * .9f), Offset(size.width * .78f, center.y * .9f))) {
                                drawLine(ink, top, end, 2.dp.toPx(), StrokeCap.Round)
                            }
                        }
                    }
                })
        }
    }
}

/** @author lycalyc */
@Composable
private fun Welcome(onPick: (String) -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Dawn(Modifier.size(76.dp))
        Text(stringResource(R.string.chat_welcome), style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Text(stringResource(R.string.chat_notice), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        for ((icon, label) in listOf(R.drawable.ic_dock_moon to R.string.chat_sleep,
            R.drawable.ic_dock_run to R.string.chat_exercise, R.drawable.ic_goals to R.string.chat_goal)) {
            val question = stringResource(label)
            DayWellCard(onClick = { onPick(question) }) {
                Row(Modifier.fillMaxWidth().padding(DayWellSpacing.cardPadding), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(painterResource(icon), null, Modifier.size(22.dp))
                    Text(question, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Icon(painterResource(R.drawable.ic_dock_next), null, Modifier.size(18.dp))
                }
            }
        }
    }
}


/** @author lycalyc */
@Composable
private fun ChatActions(model: ChatViewModel, compact: Boolean) {
    var history by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    IconButton(onClick = { history = true }, enabled = !model.busy) {
        Icon(painterResource(R.drawable.ic_history), stringResource(R.string.chat_history))
    }
    if (compact) {
        IconButton(onClick = { model.open(null) }, enabled = !model.busy) {
            Icon(painterResource(R.drawable.ic_dock_add), stringResource(R.string.chat_new))
        }
    } else Surface(onClick = { model.open(null) }, enabled = !model.busy,
        shape = CircleShape, color = Mint, contentColor = Pine) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_dock_add), null, Modifier.size(16.dp))
            Spacer(Modifier.width(DayWellSpacing.compact))
            Text(stringResource(R.string.chat_new), style = MaterialTheme.typography.labelLarge)
        }
    }
    if (history) AlertDialog(
        shape = DayWellShapes.dialog, containerColor = MaterialTheme.colorScheme.surface,
        onDismissRequest = { history = false },
        title = { Text(stringResource(R.string.chat_history)) },
        text = {
            if (model.sessions.isEmpty()) DayWellEmptyState(stringResource(R.string.chat_empty), icon = R.drawable.ic_history)
            else LazyColumn(Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(model.sessions.size) { index ->
                    val chat = model.sessions[index]
                    val selected = chat.sessionId == model.active?.sessionId
                    Surface(onClick = { history = false; model.open(chat) },
                        shape = DayWellShapes.record,
                        color = if (selected) Night else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurface) {
                        Text(chat.title, Modifier.fillMaxWidth().padding(14.dp), maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { history = false }) { Text(stringResource(R.string.chat_close)) } },
        dismissButton = {
            if (model.active != null) TextButton(onClick = { history = false; deleting = true }) {
                Text(stringResource(R.string.chat_delete_current), color = MaterialTheme.colorScheme.error)
            }
        }
    )
    if (deleting) DayWellDialog(
        title = R.string.chat_confirm, confirm = R.string.chat_delete, cancel = R.string.chat_cancel,
        onDismiss = { deleting = false }, onConfirm = { deleting = false; model.deleteCurrent() },
        destructive = true,
    ) { Text(model.active?.title.orEmpty(), maxLines = 3) }
}
