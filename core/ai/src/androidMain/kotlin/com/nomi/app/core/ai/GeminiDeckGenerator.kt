package com.nomi.app.core.ai

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.PublicPreviewAPI
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LanguageLevel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class GeneratedCardDto(
    val word: String,
    val description: String,
    val translation: String,
    // Optional: server prompt templates that predate transcription simply omit it.
    val transcription: String? = null,
    // Optional: server prompt templates that predate example sentences simply omit it.
    val example: String? = null,
)

private fun GeneratedCardDto.toGeneratedCard() =
    GeneratedCard(
        word = word,
        description = description,
        translation = translation,
        transcription = transcription?.takeIf { it.isNotBlank() },
        example = example?.takeIf { it.isNotBlank() },
    )

@Serializable
private data class GeneratedDecksResponseDto(
    val decks: List<GeneratedDeckDto>,
)

@Serializable
private data class GeneratedDeckDto(
    val deckName: String,
    val cards: List<GeneratedCardDto>,
)

/** [DeckGenerator] backed directly by Firebase AI Logic Cloud Function on Android. */
class GeminiDeckGenerator(private val scope: CoroutineScope) : DeckGenerator {

    // Initialize the Gemini Developer API backend service
    // Create a `TemplateGenerativeModel` instance
    @OptIn(PublicPreviewAPI::class)
    val model = Firebase.ai(backend = GenerativeBackend.googleAI()).templateGenerativeModel()

    @OptIn(PublicPreviewAPI::class)
    override fun generateDeckByTitle(
        name: String,
        learningLanguage: Language,
        nativeLanguage: Language,
        level: LanguageLevel,
        wordCount: Int,
        onResult: (List<GeneratedCard>) -> Unit,
        onError: (Throwable) -> Unit
    ) {
        scope.launch {
            try {
                val requestData = hashMapOf(
                    "name" to name,
                    "learningEndonym" to learningLanguage.endonym,
                    "nativeEndonym" to nativeLanguage.endonym,
                    "levelCode" to level.code,
                    "levelDisplayName" to level.displayName,
                    "count" to wordCount
                )

                val result = model.generateContent(
                    "generate-language-deck-by-title",
                    requestData,
                )

                onResult(parseCards(result.text))
            } catch (e: Exception) {
                onError(e)
            }
        }
    }

    @OptIn(PublicPreviewAPI::class)
    override fun generateDeckByTitles(
        names: List<String>,
        learningLanguage: Language,
        nativeLanguage: Language,
        level: LanguageLevel,
        onResult: (Map<String, List<GeneratedCard>>) -> Unit,
        onError: (Throwable) -> Unit
    ) {
        scope.launch {
            try {
                val requestData = hashMapOf(
                    "names" to names,
                    "learningEndonym" to learningLanguage.endonym,
                    "nativeEndonym" to nativeLanguage.endonym,
                    "levelCode" to level.code,
                    "levelDisplayName" to level.displayName,
                )

                val result = model.generateContent(
                    "generate-language-deck-by-titles",
                    requestData,
                )

                onResult(parseDecks(result.text))
            } catch (e: Exception) {
                onError(e)
            }
        }
    }

    @OptIn(PublicPreviewAPI::class)
    override fun generateDeckByText(
        text: String,
        name: String,
        learningLanguage: Language,
        nativeLanguage: Language,
        level: LanguageLevel,
        onResult: (List<GeneratedCard>) -> Unit,
        onError: (Throwable) -> Unit
    ) {
        scope.launch {
            try {
                val requestData = hashMapOf(
                    "text" to text,
                    "name" to name,
                    "learningEndonym" to learningLanguage.endonym,
                    "nativeEndonym" to nativeLanguage.endonym,
                    "levelCode" to level.code,
                    "levelDisplayName" to level.displayName,
                )

                val result = model.generateContent(
                    "generate-language-deck-by-text",
                    requestData,
                )

                onResult(parseCards(result.text))
            } catch (e: Exception) {
                onError(e)
            }
        }
    }

    private fun parseCards(jsonResponse: String?): List<GeneratedCard> {
        val json = jsonResponse
            ?: throw IllegalStateException("Expected string response containing JSON array")
        return Json.decodeFromString<List<GeneratedCardDto>>(json)
            .map { it.toGeneratedCard() }
    }

    private fun parseDecks(jsonResponse: String?): Map<String, List<GeneratedCard>> {
        val json = jsonResponse
            ?: throw IllegalStateException("Expected string response containing JSON object")
        return Json.decodeFromString<GeneratedDecksResponseDto>(json).decks
            .associate { deck ->
                deck.deckName to deck.cards.map { it.toGeneratedCard() }
            }
    }
}
