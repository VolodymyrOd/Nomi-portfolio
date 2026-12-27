package com.nomi.app

import com.nomi.app.resources.Res
import com.nomi.app.resources.button_cancel
import com.nomi.app.resources.button_save
import com.nomi.app.resources.error_generic
import com.nomi.app.resources.error_network
import com.nomi.app.resources.welcome_title
import org.jetbrains.compose.resources.getString

/**
 * Suspend accessors for localized strings, exposed to Swift/SwiftUI
 * through the Shared framework (Kotlin `suspend` -> Swift `async`).
 */
object SharedStrings {
    suspend fun welcomeTitle(): String = getString(Res.string.welcome_title)
    suspend fun buttonSave(): String = getString(Res.string.button_save)
    suspend fun buttonCancel(): String = getString(Res.string.button_cancel)
    suspend fun errorNetwork(): String = getString(Res.string.error_network)
    suspend fun errorGeneric(): String = getString(Res.string.error_generic)
}
