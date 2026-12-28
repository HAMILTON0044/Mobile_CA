package com.daywell.app

import com.daywell.app.ui.theme.DayWellTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.daywell.app.feature.auth.AuthState
import com.daywell.app.feature.auth.LoginScreen
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** @author A */
class LoginScreenTest {
    @get:Rule val ui = createComposeRule()

    @Test
    fun longAddressExpandsTheEmailField() {
        ui.setContent { DayWellTheme { LoginScreen(AuthState.Login()) { _, _, _ -> } } }
        val email = ui.onAllNodes(hasSetTextAction())[0]
        val initialHeight = email.fetchSemanticsNode().size.height
        val address = "a".repeat(64) + "@" + "example.".repeat(16) + "org"
        email.performTextReplacement(address)
        email.assertTextContains(address)
        assertTrue(email.fetchSemanticsNode().size.height > initialHeight)
    }

    @Test
    fun pasteExplainsWhatWasKeptAndSubmitsOnlyTheAddress() {
        var sent: String? = null
        ui.setContent { DayWellTheme { LoginScreen(AuthState.Login()) { email, _, _ -> sent = email } } }
        val fields = ui.onAllNodes(hasSetTextAction())
        fields[0].performTextInput("name@example.org\nPassword\tinvalid-example")
        ui.onNodeWithText("Kept only", substring = true, useUnmergedTree = true).assertIsDisplayed()
        fields[1].performTextInput("x".repeat(6))
        ui.onNodeWithText("Sign in").performScrollTo().performClick()
        ui.runOnIdle { assertEquals("name@example.org", sent) }
    }

    @Test
    fun registrationBlocksInvalidAddressAndMismatchedPasswords() {
        var registered = false
        ui.setContent { DayWellTheme(darkTheme = true) { LoginScreen(AuthState.Login()) { _, _, register -> registered = register } } }
        val submit = ui.onNode(hasClickAction() and hasText("Create account"))
        submit.performScrollTo().performClick()
        val fields = ui.onAllNodes(hasSetTextAction())
        fields[0].performTextInput("name@invalid")
        fields[1].performTextInput("x".repeat(8))
        fields[2].performTextInput("x".repeat(7))
        submit.performScrollTo().performClick()
        ui.onNodeWithText("Enter an email like", substring = true, useUnmergedTree = true).assertExists()
        ui.onNodeWithText("Passwords don’t match.", useUnmergedTree = true).assertExists()
        ui.runOnIdle { assertFalse(registered) }
        fields[0].performTextReplacement("name@example.org")
        fields[2].performTextReplacement("x".repeat(8))
        submit.performScrollTo().performClick()
        ui.runOnIdle { assertTrue(registered) }
    }
}
