package com.daywell.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.daywell.app.R

/** Secondary screens keep the title below navigation. Chat keeps one row above the keyboard. @author D */
@Composable
internal fun DayWellTopBar(
    title: Int, onBack: (() -> Unit)? = null, modifier: Modifier = Modifier,
    enabled: Boolean = true, compact: Boolean = false, actions: @Composable () -> Unit = {},
) {
    val stacked = onBack != null && !compact
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                IconButton(onClick = onBack, enabled = enabled, modifier = Modifier.size(48.dp)) {
                    Icon(painterResource(R.drawable.ic_profile_back), stringResource(R.string.back), Modifier.size(24.dp))
                }
            }
            if (stacked) Spacer(Modifier.weight(1f))
            else Text(stringResource(title), Modifier.weight(1f).semantics { heading() },
                maxLines = if (compact) 1 else Int.MAX_VALUE, overflow = TextOverflow.Ellipsis,
                style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium)
            actions()
        }
        if (stacked) {
            Text(stringResource(title), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
        }
    }
}
