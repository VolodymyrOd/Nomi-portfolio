package com.nomi.app.core.model

import kotlinx.serialization.Serializable

/**
 * Method used to create a new deck
 */
@Serializable
enum class DeckCreationMethod {
    Manual,
    Photo,
    Text,
    File,
    Url,
    YouTube,
    Pdf,
    AI
}
