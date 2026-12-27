package com.nomi.app.core.designsystem.components

/** Max character counts for [NomiTextField]/[NomiTextArea] inputs across the app. */
object InputLimits {
    // name, phrase
    const val SHORT_TEXT_MAX_LENGTH = 100
    // description, example sentence
    const val LONG_TEXT_MAX_LENGTH = 500
    // long text
    const val SOURCE_TEXT_MAX_LENGTH = 10000
    const val URL_MAX_LENGTH = 500
    const val EMAIL_MAX_LENGTH = 254
    const val PASSWORD_MAX_LENGTH = 64
}
