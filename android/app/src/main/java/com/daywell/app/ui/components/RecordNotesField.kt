package com.daywell.app.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.daywell.app.R
import com.daywell.app.feature.exercise.characters

/** @author C, D */
@Composable
internal fun RecordNotesField(note: String, enabled: Boolean, change: (String) -> Unit) {
    val count = note.characters()
    OutlinedTextField(
        value = note, onValueChange = change, enabled = enabled, minLines = 2, maxLines = 5,
        modifier = Modifier.fillMaxWidth().testTag("note"), shape = MaterialTheme.shapes.medium,
        label = { Text(stringResource(R.string.ex_note)) },
        isError = count > 300,
        supportingText = {
            Text(if (count > 300) stringResource(R.string.ex_note_error)
                else stringResource(R.string.ex_counter, count, 300))
        },
    )
}
