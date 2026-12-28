package com.daywell.app.ui.components

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.daywell.app.ui.theme.DayWellShapes

/** Dismiss and confirm stay separate even when the actions wrap onto two lines. @author D */
@Composable
internal fun DayWellDialog(
    title: Int, confirm: Int, cancel: Int, onConfirm: () -> Unit, onDismiss: () -> Unit,
    canConfirm: Boolean = true, canDismiss: Boolean = true, destructive: Boolean = false,
    confirmModifier: Modifier = Modifier, content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = { if (canDismiss) onDismiss() },
        shape = DayWellShapes.dialog, containerColor = colors.surface,
        title = { Text(stringResource(title), style = MaterialTheme.typography.titleLarge) },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) { content() } },
        confirmButton = {
            Button(
                onClick = onConfirm, enabled = canConfirm, modifier = confirmModifier.heightIn(min = 48.dp),
                shape = DayWellShapes.pill,
                colors = if (destructive) ButtonDefaults.buttonColors(
                    containerColor = colors.error, contentColor = colors.onError,
                ) else ButtonDefaults.buttonColors(),
            ) { Text(stringResource(confirm)) }
        },
        dismissButton = { DayWellTextButton(stringResource(cancel), onDismiss, enabled = canDismiss) },
    )
}
