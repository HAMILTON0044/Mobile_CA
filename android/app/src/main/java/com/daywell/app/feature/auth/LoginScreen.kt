package com.daywell.app.feature.auth

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.daywell.app.R
import com.daywell.app.ui.components.PlaceholderScreen

/** @author D */
@Composable
fun LoginScreen(onContinue: () -> Unit) {
    PlaceholderScreen(stringResource(R.string.login), stringResource(R.string.login_preview)) {
        Button(onClick = onContinue) { Text(stringResource(R.string.preview_home)) }
    }
}
