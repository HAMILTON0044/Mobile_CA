package com.daywell.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** @author D */
class DayWellThemeTest {
    /** @author D */
    @Test
    fun textStaysReadableOnBothPalettesAndLandscapeCards() {
        for (scheme in listOf(DayWellLightColors, DayWellDarkColors)) {
            with(scheme) {
                for (base in listOf(background, surface, surfaceContainerLow, surfaceContainer, surfaceContainerHigh)) {
                    checkContrast(onSurface, base)
                    checkContrast(onSurfaceVariant, base)
                    checkContrast(primary, base)
                }
                checkContrast(onPrimary, primary)
                checkContrast(onSecondaryContainer, secondaryContainer)
                checkContrast(onTertiaryContainer, tertiaryContainer)
                checkContrast(error, background)
                checkContrast(onError, error)
                checkContrast(onErrorContainer, errorContainer)
            }
        }
        checkContrast(Color.White, DayWellColors.Night)
        checkContrast(DayWellColors.Mint, DayWellColors.Night)
        checkContrast(DayWellColors.Pine, DayWellColors.Mint)
        checkContrast(Color.White, DayWellColors.Chat)
    }

    /** @author D */
    private fun checkContrast(ink: Color, base: Color) {
        val a = ink.luminance()
        val b = base.luminance()
        val ratio = (maxOf(a, b) + .05f) / (minOf(a, b) + .05f)
        assertTrue("$ink on $base has contrast $ratio", ratio >= 4.5f)
    }
}
