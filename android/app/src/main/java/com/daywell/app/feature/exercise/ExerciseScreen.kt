package com.daywell.app.feature.exercise

import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.daywell.app.R
import com.daywell.app.ui.components.PlaceholderScreen

/** @author D */
@Composable
fun ExerciseScreen(onBack: () -> Unit) {
    PlaceholderScreen(stringResource(R.string.exercise), stringResource(R.string.exercise_preview)) {
        OutlinedButton(onClick = onBack) { Text(stringResource(R.string.back)) }
    }
}
