package com.daywell.app.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.daywell.app.R
import com.daywell.app.ui.theme.DayWellShapes
import com.daywell.app.ui.theme.DayWellSpacing

/** The caller owns the value, input validation, and keyboard behavior. @author D */
@Composable
internal fun DayWellTextField(
    value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier,
    label: @Composable () -> Unit, enabled: Boolean = true, isError: Boolean = false,
    singleLine: Boolean = false, minLines: Int = 1, maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    placeholder: (@Composable () -> Unit)? = null, trailingIcon: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null, supportingText: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    val scheme = MaterialTheme.colorScheme
    OutlinedTextField(
        value, onValueChange, modifier, enabled = enabled, label = label, isError = isError,
        singleLine = singleLine, minLines = minLines, maxLines = maxLines,
        placeholder = placeholder, trailingIcon = trailingIcon, suffix = suffix, supportingText = supportingText,
        keyboardOptions = keyboardOptions, keyboardActions = keyboardActions, visualTransformation = visualTransformation,
        shape = DayWellShapes.field,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = scheme.surface, focusedContainerColor = scheme.surface,
            errorContainerColor = scheme.surface, unfocusedBorderColor = scheme.outline.copy(alpha = .65f),
        ),
    )
}

/** @author D */
@Composable
internal fun DayWellDateButton(
    date: String, enabled: Boolean = true, prefix: String? = null, action: String? = null, onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    OutlinedButton(
        onClick, Modifier.fillMaxWidth().heightIn(min = 56.dp), enabled = enabled,
        shape = DayWellShapes.field, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = scheme.surface, contentColor = scheme.primary),
    ) {
        Icon(painterResource(R.drawable.ic_records_date), null, Modifier.size(20.dp))
        Spacer(Modifier.width(DayWellSpacing.iconGap))
        if (prefix != null) Text(prefix, Modifier.padding(end = DayWellSpacing.iconGap))
        Text(date, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
            textAlign = if (prefix == null) TextAlign.Start else TextAlign.End,
            color = if (enabled) scheme.onSurface else LocalContentColor.current)
        if (action != null) {
            Spacer(Modifier.width(DayWellSpacing.iconGap))
            Text(action)
        }
    }
}
