package com.daywell.app

import com.daywell.app.feature.auth.*
import org.junit.Assert.*
import org.junit.Test

/** @author A */
class AuthInputTest {
    @Test
    fun pastedCredentialsNeverRemainHiddenInEmail() {
        val address = "name@example.com"
        assertEquals(EmailInput(address), emailInput("  $address  "))
        assertEquals(EmailInput(address, R.string.auth_paste_trimmed), emailInput("$address\n"))
        assertEquals(EmailInput(address, R.string.auth_paste_trimmed),
            emailInput("$address\r\nPassword\tinvalid-example"))
        for (raw in listOf("$address\nother@example.org", "name@\nexample.org", "name x@example.org")) {
            assertEquals(EmailInput("", R.string.auth_paste_invalid), emailInput(raw))
        }
    }

    @Test
    fun validateFullAddressWithoutTruncation() {
        assertNull(emailIssue("Demo.Test+tag@sub-1.example.org"))
        assertNull(emailIssue("a".repeat(64) + "@example.org"))
        for (address in listOf("x@local", "name..test@example.com", ".x@a.co", "x@-a.com", "x@a.c", "x@@a.com")) {
            assertEquals(address, R.string.auth_email_format, emailIssue(address))
        }
        val long = "a".repeat(65) + "@example.com"
        assertEquals(long, emailInput(long).value)
        assertEquals(R.string.auth_email_length, emailIssue(long))
    }

    @Test
    fun registrationMinimumDoesNotBlockExistingAccounts() {
        assertNull(passwordIssue("x".repeat(6), false))
        assertEquals(R.string.auth_short, passwordIssue("x".repeat(7), true))
        assertNull(passwordIssue("x".repeat(8), true))
        assertEquals(R.string.auth_password_long, passwordIssue("x".repeat(257), true))
        assertEquals(R.string.auth_password_check, passwordIssue("x\ny", false))
    }
}
