package com.daywell.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.daywell.app.R

/** Fixed navigation with a scrollable form shared by sleep and exercise. @author D */
@Composable
internal fun RecordEditorLayout(
    title: Int, editing: Boolean, busy: Boolean, onBack: () -> Unit,
    onHistory: (() -> Unit)?, status: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxSize().padding(horizontal = 20.dp)) {
            RecordTopBar(title, onBack, enabled = !busy) {
                if (onHistory != null) {
                    TextButton(onClick = onHistory, enabled = !busy) {
                        Icon(painterResource(R.drawable.ic_history), null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.history))
                    }
                }
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            status()
            Column(
                Modifier.weight(1f).fillMaxWidth()
                    .verticalScroll(key(editing) { rememberScrollState() })
                    .padding(top = 6.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                content = content,
            )
        }
    }
}

/** @author D */
@Composable
internal fun RecordTopBar(
    title: Int, onBack: () -> Unit, enabled: Boolean = true, actions: @Composable () -> Unit,
) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, enabled = enabled, modifier = Modifier.size(48.dp)) {
            Icon(painterResource(R.drawable.ic_profile_back), stringResource(R.string.back))
        }
        Spacer(Modifier.weight(1f))
        actions()
    }
    Text(stringResource(title), Modifier.semantics { heading() },
        style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(12.dp))
}
