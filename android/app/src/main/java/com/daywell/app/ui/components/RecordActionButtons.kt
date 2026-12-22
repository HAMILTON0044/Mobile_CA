package com.daywell.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.daywell.app.R

/** @author C, D */
@Composable
internal fun RecordEditActions(
    saveLabel: Int, canSave: Boolean, canCancel: Boolean, onSave: () -> Unit, onCancel: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Button(onSave, enabled = canSave, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Text(stringResource(saveLabel))
        }
        TextButton(onCancel, enabled = canCancel, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(R.string.ex_cancel))
        }
    }
}

/** @author C, D */
@Composable
internal fun RecordDetailActions(editLabel: Int, enabled: Boolean, onEdit: () -> Unit, onDelete: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(onEdit, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Text(stringResource(editLabel))
        }
        OutlinedButton(onDelete, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
            Text(stringResource(R.string.ex_delete))
        }
    }
}

/** @author C, D */
@Composable
internal fun RecordConfirmation(
    deleting: Boolean, title: Int, message: String, onDismiss: () -> Unit, onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = { Text(message) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = if (deleting) Modifier.testTag("confirmDelete") else Modifier,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError),
            ) { Text(stringResource(if (deleting) R.string.ex_delete else R.string.ex_discard)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(if (deleting) R.string.ex_cancel else R.string.ex_keep))
            }
        },
    )
}
