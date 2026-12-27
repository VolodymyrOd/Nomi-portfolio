package com.nomi.app.core.ui.notifications

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import com.nomi.app.core.notifications.rememberNotificationPermissionRequester
import kotlinx.coroutines.delay

/** Lets the 300ms navigation transition settle before the system dialog pops. */
private const val PROMPT_DELAY_MS = 600L

/**
 * One-shot notification permission prompt, mounted on the Home screen. Automatic
 * reminders default to ON, so the first Home visit after onboarding has to ask for
 * permission and arm the schedule; afterwards Settings owns the permission flow.
 *
 * Only owns the system dialog: whether to ask ([shouldPrompt]) and what a decision means
 * ([onResult]) are the caller's ViewModel's business.
 */
@Composable
fun NotificationPermissionGate(
    shouldPrompt: Boolean,
    onPrompted: () -> Unit,
    onResult: (granted: Boolean) -> Unit
) {
    val currentOnPrompted by rememberUpdatedState(onPrompted)
    val requester = rememberNotificationPermissionRequester(onResult)

    LaunchedEffect(shouldPrompt) {
        if (shouldPrompt) {
            delay(PROMPT_DELAY_MS)
            currentOnPrompted()
            requester.request()
        }
    }
}
