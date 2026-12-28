package com.daywell.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.daywell.app.feature.goals.DailyGoals
import com.daywell.app.feature.goals.GoalsEditor
import com.daywell.app.ui.components.DayWellButton
import com.daywell.app.ui.components.DayWellTopBar
import com.daywell.app.ui.theme.DayWellTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** @author D */
class DayWellComponentsTest {
    @get:Rule val ui = createComposeRule()

    /** Simulate a 320 dp screen with 20 dp margins, without changing the device settings. @author D */
    @Test fun goalsRemainUsableAtNarrowWidthWithLargeText() {
        var saved: DailyGoals? = null
        ui.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.3f)) {
                DayWellTheme(darkTheme = true) {
                    Column(Modifier.width(280.dp).verticalScroll(rememberScrollState())) {
                        DayWellTopBar(R.string.goals_edit, onBack = {})
                        GoalsEditor(DailyGoals(null, null), busy = false, error = null) { saved = it }
                    }
                }
            }
        }
        ui.onNodeWithContentDescription("Back").assertHeightIsAtLeast(48.dp)
        ui.onNodeWithText("8 h").performScrollTo().assertIsDisplayed().performClick()
        ui.onNodeWithText("60 min").performScrollTo().assertIsDisplayed().performClick()
        ui.onNodeWithText("Save changes").performScrollTo().assertHeightIsAtLeast(52.dp).performClick()
        ui.runOnIdle { assertEquals(DailyGoals(480, 60), saved) }
    }

    /** @author D */
    @Test fun loadingButtonPreventsRepeatedSubmission() {
        ui.setContent {
            DayWellTheme { DayWellButton("Saving", onClick = { error("Unexpected submission") }, loading = true) }
        }
        ui.onNodeWithText("Saving").assertIsNotEnabled()
    }
}
