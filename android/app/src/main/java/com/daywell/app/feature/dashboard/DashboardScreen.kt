package com.daywell.app.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.daywell.app.R
import com.daywell.app.ui.components.PlaceholderScreen

/** @author D */
@Composable
fun DashboardScreen(
    onSleep: () -> Unit,
    onExercise: () -> Unit,
    onReturnToLogin: () -> Unit,
) {
    PlaceholderScreen(stringResource(R.string.home), stringResource(R.string.home_preview)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onSleep) { Text(stringResource(R.string.sleep)) }
            Button(onClick = onExercise) { Text(stringResource(R.string.exercise)) }
        }
        TextButton(onClick = onReturnToLogin) { Text(stringResource(R.string.back_to_login)) }
    }
}
