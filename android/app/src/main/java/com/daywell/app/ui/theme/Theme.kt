package com.daywell.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/** Follow system brightness while keeping DayWell colors independent of wallpaper. @author D */
@Composable
fun DayWellTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DayWellDarkColors else DayWellLightColors,
        typography = DayWellTypography,
        shapes = DayWellShapes.material,
        content = content,
    )
}
