package com.nomi.app.core.analytics

/**
 * Re-publishes the user-scoped analytics dimensions. A contract of its own because the snapshot
 * is assembled from settings, decks, statistics and the auth session - more than any feature
 * should see just to say "the profile changed".
 */
fun interface UserPropertiesRefresher {
    suspend fun refresh()
}
