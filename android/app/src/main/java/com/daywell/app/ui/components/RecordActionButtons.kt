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
        DayWellButton(stringResource(saveLabel), onSave, enabled = canSave)
        DayWellTextButton(stringResource(R.string.ex_cancel), onCancel, Modifier.fillMaxWidth(), enabled = canCancel)
    }
}

/** @author C, D */
@Composable
internal fun RecordDetailActions(editLabel: Int, enabled: Boolean, onEdit: () -> Unit, onDelete: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DayWellButton(stringResource(editLabel), onEdit, enabled = enabled)
        DayWellOutlinedButton(stringResource(R.string.ex_delete), onDelete, enabled = enabled, destructive = true)
    }
}

/** @author C, D */
@Composable
internal fun RecordConfirmation(
    deleting: Boolean, title: Int, message: String, onDismiss: () -> Unit, onConfirm: () -> Unit,
) {
    DayWellDialog(
        title = title, confirm = if (deleting) R.string.ex_delete else R.string.ex_discard,
        cancel = if (deleting) R.string.ex_cancel else R.string.ex_keep,
        onDismiss = onDismiss, onConfirm = onConfirm, destructive = true,
        confirmModifier = if (deleting) Modifier.testTag("confirmDelete") else Modifier,
    ) { Text(message) }
}
