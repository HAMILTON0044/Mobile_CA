package com.daywell.app.feature.auth

import com.daywell.app.R

// Keep this in sync with Authenticate in DayWell.Api.
private val addressPattern = Regex(
    """[A-Za-z0-9_+%-]+(?:\.[A-Za-z0-9_+%-]+)*@(?:[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?\.)+[A-Za-z]{2,63}"""
)

/** @author A */
internal fun emailIssue(value: String): Int? = when {
    value.isBlank() -> R.string.auth_email_required
    value.length > 254 || value.indexOf('@') > 64 -> R.string.auth_email_length
    !addressPattern.matches(value) -> R.string.auth_email_format
    else -> null
}

/** Never retain a pasted password or a second address in the email field. @author A */
internal data class EmailInput(val value: String, val notice: Int? = null)

/** @author A */
internal fun emailInput(raw: String): EmailInput {
    val trimmed = raw.trim()
    val first = trimmed.takeWhile { !it.isWhitespace() && !it.isISOControl() }
    if (first == trimmed && !raw.hasLineBreakOrTab()) return EmailInput(first)
    if (emailIssue(first) == null && trimmed.count { it == '@' } == 1) {
        return EmailInput(first, R.string.auth_paste_trimmed)
    }
    return EmailInput("", R.string.auth_paste_invalid)
}

/** @author A */
internal fun String.hasLineBreakOrTab() = any { it == '\n' || it == '\r' || it == '\t' }

/** @author A */
internal fun passwordIssue(value: String, register: Boolean): Int? = when {
    value.hasLineBreakOrTab() -> R.string.auth_password_check
    value.isBlank() -> R.string.auth_password_required
    value.length > 256 -> R.string.auth_password_long
    register && value.length < 8 -> R.string.auth_short
    else -> null
}
