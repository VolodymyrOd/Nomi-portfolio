package com.nomi.app.core.data.settings

import com.nomi.app.core.data.settings.AppSettingsKeys
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Guards [AppSettingsKeys.ALL], which account deletion iterates to erase this device's data.
 *
 * The list is hand-maintained because common code has no reflection to enumerate the constants
 * with, and a key left out of it silently survives deletion — the learner's old preferences would
 * greet whoever sets the device up next.
 */
class AppSettingsKeysTest {

    /** Bump the expected count together with every new key added to [AppSettingsKeys]. */
    @Test
    fun everyKeyIsListedExactlyOnce() {
        assertEquals(19, AppSettingsKeys.ALL.size, "a key was added without updating ALL")
        assertEquals(
            AppSettingsKeys.ALL.size,
            AppSettingsKeys.ALL.distinct().size,
            "ALL contains a duplicate key"
        )
    }

    @Test
    fun preservedKeysAreThemselvesListed() {
        assertTrue(
            AppSettingsKeys.ALL.containsAll(AppSettingsKeys.PRESERVED_ON_ACCOUNT_DELETE),
            "a preserved key is missing from ALL, so the exclusion is a no-op"
        )
    }

    @Test
    fun preservationIsTheExceptionNotTheRule() {
        val erased = AppSettingsKeys.ALL - AppSettingsKeys.PRESERVED_ON_ACCOUNT_DELETE
        assertEquals(
            AppSettingsKeys.ALL.size - AppSettingsKeys.PRESERVED_ON_ACCOUNT_DELETE.size,
            erased.size
        )
        assertTrue(
            AppSettingsKeys.KEY_ONBOARDING_COMPLETED in erased,
            "onboardingCompleted must reset — it is what routes SplashScreen back to onboarding"
        )
    }
}
