package com.daywell.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.daywell.app.R
import com.daywell.app.ui.theme.DayWellShapes
import com.daywell.app.ui.theme.DayWellSpacing

/** @author D */
@Composable
internal fun DayWellCard(
    onClick: (() -> Unit)? = null, shape: Shape = DayWellShapes.card, content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .55f))
    if (onClick == null) {
        Surface(Modifier.fillMaxWidth(), shape = shape, border = border, content = content)
    } else {
        Surface(onClick, Modifier.fillMaxWidth(), shape = shape, border = border, content = content)
    }
}

/** Non-interactive groups use the same card edges without announcing a tap action. @author D */
@Composable
internal fun DayWellPanel(content: @Composable ColumnScope.() -> Unit) {
    DayWellCard {
        Column(Modifier.fillMaxWidth().padding(DayWellSpacing.cardPadding),
            verticalArrangement = Arrangement.spacedBy(DayWellSpacing.cardGap), content = content)
    }
}

/** @author D */
@Composable
internal fun DayWellEmptyState(
    title: String, message: String? = null, icon: Int = R.drawable.ic_records_date,
    action: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().padding(vertical = DayWellSpacing.sectionGap, horizontal = DayWellSpacing.cardPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DayWellSpacing.iconGap),
    ) {
        Surface(shape = CircleShape, color = scheme.secondaryContainer) {
            Icon(painterResource(icon), null, Modifier.size(52.dp).padding(14.dp))
        }
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (message != null) Text(message, color = scheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        action?.invoke()
    }
}

/** @author D */
@Composable
internal fun DayWellError(message: String, action: (@Composable () -> Unit)? = null) {
    val colors = MaterialTheme.colorScheme
    Surface(
        Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        shape = DayWellShapes.field, color = colors.errorContainer, contentColor = colors.onErrorContainer,
    ) {
        Column(Modifier.padding(horizontal = DayWellSpacing.cardPadding, vertical = DayWellSpacing.cardGap)) {
            Text(message, style = MaterialTheme.typography.bodyMedium)
            action?.invoke()
        }
    }
}

/** @author D */
@Composable
internal fun DayWellRetry(message: String, retry: () -> Unit, enabled: Boolean = true) {
    DayWellError(message) {
        TextButton(onClick = retry, enabled = enabled,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onErrorContainer)) {
            Text(stringResource(R.string.auth_retry))
        }
    }
}
