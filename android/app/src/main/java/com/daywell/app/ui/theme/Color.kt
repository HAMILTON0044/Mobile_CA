package com.daywell.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/** Fixed illustration colors keep the foreground paired with its sky in both themes. @author D */
internal object DayWellColors {
    val Night = Color(0xFF263767)
    val Moon = Color(0xFFFFE6A8)
    val Mint = Color(0xFFD9F3E6)
    val Pine = Color(0xFF123F36)
    val Exercise = Color(0xFF217965)
    val Sunrise = Color(0xFFFFB547)
    val Chat = Color(0xFF357D83)
}

internal val DayWellLightColors = lightColorScheme(
    primary = Color(0xFF506492),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE5FF),
    onPrimaryContainer = DayWellColors.Night,
    inversePrimary = Color(0xFFB4C7FF),
    secondary = Color(0xFF5266A8),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3E7FF),
    onSecondaryContainer = Color(0xFF354A91),
    tertiary = DayWellColors.Exercise,
    onTertiary = Color.White,
    tertiaryContainer = DayWellColors.Mint,
    onTertiaryContainer = DayWellColors.Pine,
    background = Color(0xFFF8F9FD),
    onBackground = Color(0xFF252831),
    surface = Color.White,
    onSurface = Color(0xFF252831),
    surfaceVariant = Color(0xFFE6EBF4),
    onSurfaceVariant = Color(0xFF5F697D),
    surfaceDim = Color(0xFFD9DFEB),
    surfaceBright = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF0F3FA),
    surfaceContainer = Color(0xFFEBEFF8),
    surfaceContainerHigh = Color(0xFFE6EBF4),
    surfaceContainerHighest = Color(0xFFDFE5F1),
    inverseSurface = Color(0xFF2C3140),
    inverseOnSurface = Color(0xFFF1F4FC),
    outline = Color(0xFF737E92),
    outlineVariant = Color(0xFFC8D0DF),
    error = Color(0xFFC43D42),
    onError = Color.White,
    errorContainer = Color(0xFFFFDADB),
    onErrorContainer = Color(0xFF751F26),
)

internal val DayWellDarkColors = darkColorScheme(
    primary = Color(0xFFB4C7FF),
    onPrimary = Color(0xFF1E315B),
    primaryContainer = Color(0xFF344A76),
    onPrimaryContainer = Color(0xFFDCE5FF),
    inversePrimary = DayWellLightColors.primary,
    secondary = Color(0xFFBCC7FF),
    onSecondary = Color(0xFF1C2E63),
    secondaryContainer = Color(0xFF303F70),
    onSecondaryContainer = Color(0xFFE3E7FF),
    tertiary = Color(0xFF8CDBBF),
    onTertiary = Color(0xFF00382C),
    tertiaryContainer = Color(0xFF174E41),
    onTertiaryContainer = DayWellColors.Mint,
    background = Color(0xFF10141E),
    onBackground = Color(0xFFE8ECF6),
    surface = Color(0xFF171C28),
    onSurface = Color(0xFFE8ECF6),
    surfaceVariant = Color(0xFF343D50),
    onSurfaceVariant = Color(0xFFBBC4D7),
    surfaceDim = Color(0xFF10141E),
    surfaceBright = Color(0xFF363E50),
    surfaceContainerLowest = Color(0xFF0C1019),
    surfaceContainerLow = Color(0xFF1C2332),
    surfaceContainer = Color(0xFF222A3B),
    surfaceContainerHigh = Color(0xFF293244),
    surfaceContainerHighest = Color(0xFF323C50),
    inverseSurface = Color(0xFFE8ECF6),
    inverseOnSurface = Color(0xFF242B39),
    outline = Color(0xFF909CB2),
    outlineVariant = Color(0xFF414C60),
    error = Color(0xFFFFB3B5),
    onError = Color(0xFF660E16),
    errorContainer = Color(0xFF82242C),
    onErrorContainer = Color(0xFFFFDADB),
)
