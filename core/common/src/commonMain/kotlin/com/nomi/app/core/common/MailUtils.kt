package com.nomi.app.core.common


/**
 * Builds a `mailto:` URI pointing at the support inbox, pre-filled with a default
 * subject and body so the user only has to describe their issue. Opening it hands
 * off to the platform's default mail client (Gmail, Mail, etc.).
 */
fun buildHelpMailtoUri(): String {
    val subject = "Nomi — Help request"
    val body = buildString {
        appendLine("Hi Nomi team,")
        appendLine()
        appendLine("I need help with:")
        appendLine()
        appendLine("---")
        appendLine("Please describe your issue above this line.")
    }
    return "mailto:$HELP_EMAIL?subject=${encodeMailtoComponent(subject)}&body=${encodeMailtoComponent(body)}"
}

/** Percent-encodes a string for use in a `mailto:` query component (RFC 3986). */
private fun encodeMailtoComponent(value: String): String = buildString {
    for (byte in value.encodeToByteArray()) {
        val char = byte.toInt().toChar()
        if (char.isLetterOrDigit() && char.code < 128 || char in "-_.~") {
            append(char)
        } else {
            append('%')
            append(byte.toInt().and(0xFF).toString(16).uppercase().padStart(2, '0'))
        }
    }
}

/** Support address the "Get help" row opens the local mail client to. */
private const val HELP_EMAIL = "it.is.volo@gmail.com"