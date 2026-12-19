package com.daywell.app.feature.auth

import android.util.Patterns
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.daywell.app.R

/** @author D, A */
@Composable
internal fun LoginScreen(state: AuthState.Login, onLogin: (String, String, Boolean) -> Unit) {
    var register by rememberSaveable { mutableStateOf(false) }
    var confirm by remember { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    // Keep secrets out of the Activity saved state.
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var invalid by remember { mutableStateOf(false) }
    var dismissed by remember(state) { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val enabled = !state.submitting && state.message != R.string.auth_no_server
    val toggle = {
        register = !register
        password = ""
        confirm = ""
        visible = false
        dismissed = true
        invalid = false
        focus.clearFocus()
    }
    androidx.activity.compose.BackHandler(enabled = register) { if (enabled) toggle() }
    val problem = when {
        !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() || password.isEmpty() -> R.string.auth_input
        register && (password.length < 8 || password.isBlank()) -> R.string.auth_short
        register && confirm != password -> R.string.auth_mismatch
        else -> null
    }
    val submit = {
        if (enabled) {
            invalid = problem != null
            if (!invalid) {
                visible = false
                focus.clearFocus()
                onLogin(email.trim(), password, register)
            }
        }
    }
    val colors = MaterialTheme.colorScheme
    AuthLayout {
        Text(stringResource(R.string.app_name), color = colors.primary,
            style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Sunrise()
        Text(stringResource(if (register) R.string.auth_register else R.string.auth_welcome), style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(if (register) R.string.auth_short else R.string.auth_description), color = colors.onSurfaceVariant)
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            value = email,
            onValueChange = { email = it.take(254); invalid = false; dismissed = true },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.auth_email)) },
            singleLine = true,
            enabled = enabled,
            isError = invalid && !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches(),
            shape = MaterialTheme.shapes.medium,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { if (it.length <= 256) password = it; invalid = false; dismissed = true },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.auth_password)) },
            singleLine = true,
            enabled = enabled,
            isError = invalid && password.isEmpty(),
            shape = MaterialTheme.shapes.medium,
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = if (register) ImeAction.Next else ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            trailingIcon = {
                TextButton(onClick = { visible = !visible }, enabled = enabled) {
                    Text(stringResource(if (visible) R.string.auth_hide else R.string.auth_show))
                }
            },
        )
        if (register) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = confirm, onValueChange = { confirm = it; invalid = false; dismissed = true },
                modifier = Modifier.fillMaxWidth(), enabled = enabled, singleLine = true,
                label = { Text(stringResource(R.string.auth_confirm)) },
                isError = invalid && confirm != password, shape = MaterialTheme.shapes.medium,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
            )
        }
        val message = if (invalid) problem else state.message?.takeUnless { dismissed }
        if (message != null) {
            Spacer(Modifier.height(12.dp))
            Text(stringResource(message), color = colors.error, style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        Spacer(Modifier.height(24.dp))
        Button(onClick = submit, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp), enabled = enabled) {
            if (state.submitting) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
            }
            Text(stringResource(when {
                state.submitting -> R.string.auth_submitting
                register -> R.string.auth_register
                else -> R.string.auth_submit
            }),
                style = MaterialTheme.typography.titleMedium)
        }
        TextButton(onClick = toggle, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(if (register) R.string.auth_return else R.string.auth_register))
        }
    }
}

/** @author A */
@Composable
internal fun RestoreErrorScreen(onRetry: () -> Unit, onLogout: () -> Unit) {
    AuthLayout {
        Text(stringResource(R.string.auth_restore_error))
        Spacer(Modifier.height(20.dp))
        Button(onClick = onRetry, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.auth_retry)) }
        TextButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.back_to_login)) }
    }
}

/** @author A */
@Composable
private fun AuthLayout(content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Box(Modifier.safeDrawingPadding().imePadding(), contentAlignment = Alignment.Center) {
            Column(
                Modifier.widthIn(max = 480.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 28.dp, vertical = 24.dp),
                content = content,
            )
        }
    }
}

/** @author A */
@Composable
private fun Sunrise() {
    val colors = MaterialTheme.colorScheme
    Canvas(Modifier.fillMaxWidth().aspectRatio(2.65f)) {
        val w = size.width
        val h = size.height
        drawCircle(Color(0xFFFFB650), h * .25f, Offset(w * .7f, h * .43f))
        drawPath(Path().apply {
            moveTo(0f, h * .68f)
            cubicTo(w * .38f, h * .84f, w * .56f, h * .23f, w, h * .48f)
            lineTo(w, h * .66f)
            quadraticTo(w * .52f, h * .91f, 0f, h * .68f)
        }, colors.primaryContainer)
        drawPath(Path().apply {
            moveTo(0f, h * .52f)
            cubicTo(w * .32f, h * .31f, w * .60f, h * .97f, w, h * .6f)
            cubicTo(w * .66f, h * .94f, w * .24f, h * .78f, 0f, h * .68f)
        }, colors.primary)
        drawPath(Path().apply {
            moveTo(w * .23f, h * .485f)
            cubicTo(w * .48f, h * .63f, w * .15f, h * .6f, w * .4f, h * .8f)
        }, colors.surface, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
    }
}
