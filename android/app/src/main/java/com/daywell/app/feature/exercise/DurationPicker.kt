package com.daywell.app.feature.exercise

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.daywell.app.R

internal fun exerciseMinutes(hours: String, minutes: String): Int? {
    if (hours.isEmpty() && minutes.isEmpty()) return null
    if (hours.any { it !in '0'..'9' } || minutes.any { it !in '0'..'9' }) return null
    val h = hours.ifEmpty { "0" }.toIntOrNull() ?: return null
    val m = minutes.ifEmpty { "0" }.toIntOrNull() ?: return null
    if (h !in 0..24 || m !in 0..59) return null
    return (h * 60 + m).takeIf { it in 1..1440 }
}

@Composable
internal fun DurationPicker(value: String, enabled: Boolean, apply: (String) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    TextButton(enabled = enabled, onClick = { open = true }) { Text(stringResource(R.string.ex_hm)) }
    if (!open) return
    val current = value.toIntOrNull()?.takeIf { it in 1..1440 } ?: 0
    var hours by rememberSaveable { mutableStateOf((current / 60).takeIf { it > 0 }?.toString().orEmpty()) }
    var minutes by rememberSaveable { mutableStateOf((current % 60).takeIf { it > 0 }?.toString().orEmpty()) }
    val total = exerciseMinutes(hours, minutes)
    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(stringResource(R.string.ex_duration_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val keyboard = KeyboardOptions(keyboardType = KeyboardType.Number)
                    OutlinedTextField(hours, { hours = it }, Modifier.weight(1f), singleLine = true,
                        keyboardOptions = keyboard, label = { Text(stringResource(R.string.ex_hours)) })
                    OutlinedTextField(minutes, { minutes = it }, Modifier.weight(1f), singleLine = true,
                        keyboardOptions = keyboard, label = { Text(stringResource(R.string.ex_mins)) })
                }
                if (total != null) Text(stringResource(R.string.ex_minutes, total))
                else Text(stringResource(R.string.ex_duration_error))
            }
        },
        confirmButton = {
            Button(enabled = total != null, onClick = {
                total?.let { apply(it.toString()) }
                open = false
            }) { Text(stringResource(R.string.ex_apply)) }
        },
        dismissButton = {
            TextButton(onClick = { open = false }) { Text(stringResource(R.string.ex_cancel)) }
        }
    )
}
