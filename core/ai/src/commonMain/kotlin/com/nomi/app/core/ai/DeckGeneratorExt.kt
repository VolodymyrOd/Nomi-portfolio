package com.nomi.app.core.ai

import com.nomi.app.core.model.Interest
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LanguageLevel
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

suspend fun DeckGenerator.generateDeckByTitleSuspend(
    name: String,
    learningLanguage: Language,
    nativeLanguage: Language,
    level: LanguageLevel,
    wordCount: Int
): List<GeneratedCard> = suspendCancellableCoroutine { cont ->
    generateDeckByTitle(
        name, learningLanguage, nativeLanguage, level, wordCount,
        onResult = { cont.resume(it) },
        onError = { cont.resumeWithException(it) }
    )
}

suspend fun DeckGenerator.generateDeckByTextSuspend(
    text: String,
    name: String,
    learningLanguage: Language,
    nativeLanguage: Language,
    level: LanguageLevel,
): List<GeneratedCard> = suspendCancellableCoroutine { cont ->
    generateDeckByText(
        text, name, learningLanguage, nativeLanguage, level,
        onResult = { cont.resume(it) },
        onError = { cont.resumeWithException(it) }
    )
}

/**
 * Generates one themed deck per interest topic, running the requests concurrently.
 * Used at the end of onboarding to turn the learner's picked interests into starter decks.
 * The [names] are the interests' [Interest.topic]s; the result is re-keyed back to [Interest].
 */
suspend fun DeckGenerator.generateDeckByTitlesSuspend(
    names: List<String>,
    learningLanguage: Language,
    nativeLanguage: Language,
    level: LanguageLevel,
): Map<Interest, List<GeneratedCard>> = suspendCancellableCoroutine { cont ->
    generateDeckByTitles(
        names,
        learningLanguage,
        nativeLanguage,
        level,
        onResult = { byTitle ->
            val byInterest = byTitle.mapNotNull { (title, cards) ->
                Interest.entries.find { it.topic == title }?.let { it to cards }
            }.toMap()
            cont.resume(byInterest)
        },
        onError = { cont.resumeWithException(it) }
    )
}
