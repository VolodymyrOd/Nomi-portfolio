package com.nomi.app.core.model

/**
 * Topics the learner cares about, picked during onboarding (step 5).
 * [topic] is a stable English phrase used both as the persistence key
 * and as the subject sent to the AI when generating themed decks.
 */
enum class Interest(val emoji: String, val topic: String) {
    Travel("✈️", "Travel"),
    Food("🍳", "Food & Cooking"),
    Sports("🏀", "Sports"),
    Music("🎵", "Music"),
    Movies("🎬", "Movies & TV"),
    Technology("💻", "Technology"),
    Business("💼", "Business & Work"),
    Health("💪", "Health & Fitness"),
    Nature("🌿", "Nature & Animals"),
    Art("🎨", "Art & Culture"),
}
