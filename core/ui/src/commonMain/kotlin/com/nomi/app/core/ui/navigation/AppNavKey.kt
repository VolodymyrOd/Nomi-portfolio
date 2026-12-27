package com.nomi.app.core.ui.navigation

import androidx.navigation3.runtime.NavKey

/**
 * A destination of the app. Each feature module declares its own keys; the app shell only ever
 * sees this contract, which is what lets features stay unaware of one another.
 *
 * Analytics identity is part of the contract rather than a lookup table in the shell: a key
 * cannot be declared without naming its screen, which keeps `screen_view` complete as the app
 * grows.
 */
interface AppNavKey : NavKey {

    /**
     * Stable `screen_view` name, lower snake_case. A literal rather than the class name:
     * obfuscation renames classes in release builds, and a refactor must not silently split one
     * screen's history into two GA4 dimensions.
     */
    val screenName: String

    /**
     * The key's arguments, reduced to reportable dimensions.
     *
     * Raw deck and card ids are deliberately left out. They are unbounded identifiers of the
     * learner's own content: as GA4 dimensions they collapse into `(other)` almost immediately,
     * and they would turn a usage report into a record of what each person is studying.
     */
    val analyticsParams: Map<String, Any> get() = emptyMap()
}
