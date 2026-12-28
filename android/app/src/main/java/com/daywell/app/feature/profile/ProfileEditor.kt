package com.daywell.app.feature.profile

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.daywell.app.R
import com.daywell.app.core.recordToday
import com.daywell.app.ui.components.*

/** @author A */
internal fun validWeight(text: String): Boolean = text.isEmpty() ||
    (text.matches(Regex("""[0-9]{1,3}(\.[0-9])?""")) && text.toDouble() in 1.0..999.9)

/** @author A */
@Composable
internal fun ProfileEditor(
    current: ProfileFields, busy: Boolean, error: Int?, onSave: (ProfileFields) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(current.displayName.orEmpty()) }
    var avatar by rememberSaveable { mutableStateOf(current.avatar) }
    var year by rememberSaveable { mutableStateOf(current.birthYear?.toString().orEmpty()) }
    var height by rememberSaveable { mutableStateOf(current.heightCm?.toString().orEmpty()) }
    var weight by rememberSaveable { mutableStateOf(current.weightKg?.toString().orEmpty()) }
    val thisYear = recordToday().year
    val badName = name.trim().length > 40 || name.any(Char::isISOControl)
    val badYear = year.isNotEmpty() && year.toIntOrNull() !in 1900..thisYear
    val badHeight = height.isNotEmpty() && height.toIntOrNull() !in 1..300
    val badWeight = !validWeight(weight)
    Text(stringResource(R.string.profile_avatar), style = MaterialTheme.typography.titleMedium)
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.SpaceBetween) {
        avatarNames.forEach { (id, title) ->
            val selected = avatar == id
            val label = stringResource(title)
            Box(
                Modifier.weight(1f).sizeIn(minHeight = 56.dp)
                    .selectable(selected, enabled = !busy, role = Role.RadioButton) { avatar = id }
                    .semantics { contentDescription = label },
                contentAlignment = Alignment.Center,
            ) {
                val ring = if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    else Modifier
                ProfileAvatar(id, Modifier.size(68.dp).then(ring).padding(5.dp))
            }
        }
    }
    Text(stringResource(R.string.profile_hint), color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium)
    Field(name, R.string.profile_name, busy, if (badName) stringResource(R.string.profile_name_error) else null,
        keyboard = KeyboardType.Text) { name = it }
    Field(year, R.string.profile_birth, busy, if (badYear) stringResource(R.string.profile_year_error, thisYear) else null) {
        year = it
    }
    Field(height, R.string.profile_height, busy, if (badHeight) stringResource(R.string.profile_height_error) else null,
        unit = "cm") { height = it }
    Field(weight, R.string.profile_weight, busy, if (badWeight) stringResource(R.string.profile_weight_error) else null,
        unit = "kg", keyboard = KeyboardType.Decimal) { weight = it.replace(',', '.') }

    val fields = ProfileFields(name.trim().ifBlank { null }, avatar, year.toIntOrNull(),
        height.toIntOrNull(), weight.toDoubleOrNull())
    if (error != null) Text(stringResource(error), color = MaterialTheme.colorScheme.error)
    DayWellButton(
        label = stringResource(if (busy) R.string.profile_saving else R.string.profile_save),
        onClick = { onSave(fields) }, loading = busy,
        enabled = !busy && !badName && !badYear && !badHeight && !badWeight && fields != current,
    )
}

/** @author A */
@Composable
private fun Field(
    value: String, label: Int, busy: Boolean, problem: String?,
    unit: String? = null, keyboard: KeyboardType = KeyboardType.Number, onChange: (String) -> Unit,
) {
    DayWellTextField(
        value, onChange, Modifier.fillMaxWidth(), enabled = !busy,
        singleLine = true,
        label = { Text(stringResource(label)) },
        suffix = if (unit != null) ({ Text(unit) }) else null,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard,
            imeAction = if (label == R.string.profile_weight) ImeAction.Done else ImeAction.Next),
        isError = problem != null,
        supportingText = if (problem != null) ({ Text(problem) }) else null,
    )
}
