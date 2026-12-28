package com.daywell.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.daywell.app.ui.theme.DayWellShapes
import com.daywell.app.ui.theme.DayWellSpacing

/** @author D */
@Composable
internal fun DayWellButton(
    label: String, onClick: () -> Unit, modifier: Modifier = Modifier.fillMaxWidth(),
    enabled: Boolean = true, loading: Boolean = false,
) {
    Button(onClick, modifier.heightIn(min = 52.dp), enabled = enabled && !loading, shape = DayWellShapes.pill) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
            Spacer(Modifier.width(DayWellSpacing.iconGap))
        }
        Text(label)
    }
}

/** Deletion is outlined until the user reaches the confirmation dialog. @author D */
@Composable
internal fun DayWellOutlinedButton(
    label: String, onClick: () -> Unit, enabled: Boolean = true, destructive: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    OutlinedButton(
        onClick, Modifier.fillMaxWidth().heightIn(min = 48.dp), enabled = enabled, shape = DayWellShapes.pill,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = if (destructive) scheme.error else scheme.primary),
        border = BorderStroke(1.dp, if (destructive && enabled) scheme.error.copy(alpha = .5f) else scheme.outlineVariant),
    ) { Text(label) }
}

/** @author D */
@Composable
internal fun DayWellTextButton(
    label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: Int? = null,
) {
    TextButton(onClick, modifier.heightIn(min = 48.dp), enabled = enabled, shape = DayWellShapes.pill) {
        if (icon != null) {
            Icon(painterResource(icon), null, Modifier.size(18.dp))
            Spacer(Modifier.width(DayWellSpacing.iconGap))
        }
        Text(label)
    }
}

/** @author D */
@Composable
internal fun DayWellFilterChip(
    selected: Boolean, onClick: () -> Unit, label: @Composable () -> Unit, enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    FilterChip(
        selected, onClick, enabled = enabled, leadingIcon = leadingIcon, shape = DayWellShapes.pill,
        label = { ProvideTextStyle(MaterialTheme.typography.titleSmall, label) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = scheme.surface, labelColor = scheme.onSurfaceVariant,
            iconColor = scheme.onSurfaceVariant, selectedContainerColor = scheme.primary,
            selectedLabelColor = scheme.onPrimary, selectedLeadingIconColor = scheme.onPrimary,
        ),
        border = FilterChipDefaults.filterChipBorder(enabled, selected, borderColor = scheme.outlineVariant),
    )
}
