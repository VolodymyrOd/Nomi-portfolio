package com.nomi.app.core.ai

import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LanguageLevel

/**
 * A [DeckGenerator] that answers from a built-in English word list instead of calling a model,
 * for builds made without a Firebase project.
 *
 * It keeps every flow that ends in generation usable - onboarding's starter decks, a deck from a
 * topic, an import from text, a page or a video, AI autofill - so they can be tried without
 * credentials. The words are real; the choice is not: a topic picks a slice of the list, and a
 * text keeps the list's words that occur in it, topping up from the list when there are few.
 * Translations exist for Ukrainian and Spanish; any other native language gets the English
 * definition in their place.
 */
class DemoDeckGenerator : DeckGenerator {

    override fun generateDeckByTitle(
        name: String,
        learningLanguage: Language,
        nativeLanguage: Language,
        level: LanguageLevel,
        wordCount: Int,
        onResult: (List<GeneratedCard>) -> Unit,
        onError: (Throwable) -> Unit
    ) = onResult(slice(name, wordCount).map { it.toCard(nativeLanguage) })

    override fun generateDeckByTitles(
        names: List<String>,
        learningLanguage: Language,
        nativeLanguage: Language,
        level: LanguageLevel,
        onResult: (Map<String, List<GeneratedCard>>) -> Unit,
        onError: (Throwable) -> Unit
    ) = onResult(names.associateWith { name -> slice(name, STARTER_DECK_SIZE).map { it.toCard(nativeLanguage) } })

    override fun generateDeckByText(
        text: String,
        name: String,
        learningLanguage: Language,
        nativeLanguage: Language,
        level: LanguageLevel,
        onResult: (List<GeneratedCard>) -> Unit,
        onError: (Throwable) -> Unit
    ) {
        val tokens = WORD.findAll(text.lowercase()).map { it.value }.toSet()
        // A single token is the "fill in this card" request: describe exactly that word.
        if (tokens.size == 1) {
            val word = tokens.single()
            onResult(listOf(WORDS.find { it.word == word }?.toCard(nativeLanguage) ?: unknown(word)))
            return
        }
        val found = WORDS.filter { it.word in tokens }
        val topUp = slice(name, (TEXT_DECK_SIZE - found.size).coerceAtLeast(0)).filterNot { it in found }
        onResult((found + topUp).map { it.toCard(nativeLanguage) })
    }

    /** A stable, name-dependent run of the list, so two decks rarely start with the same words. */
    private fun slice(seed: String, count: Int): List<Entry> {
        val start = seed.hashCode().mod(WORDS.size)
        return List(count.coerceIn(0, WORDS.size)) { WORDS[(start + it) % WORDS.size] }
    }

    private fun unknown(word: String) = GeneratedCard(
        word = word,
        description = "Not in the demo word list - edit this card to add a definition.",
        translation = word
    )

    private data class Entry(
        val word: String,
        val transcription: String,
        val definition: String,
        val example: String,
        val ukrainian: String,
        val spanish: String
    ) {
        fun toCard(nativeLanguage: Language) = GeneratedCard(
            word = word,
            description = definition,
            translation = when (nativeLanguage) {
                Language.Ukrainian -> ukrainian
                Language.Spanish -> spanish
                else -> definition
            },
            transcription = transcription,
            example = example
        )
    }

    private companion object {
        const val STARTER_DECK_SIZE = 8
        const val TEXT_DECK_SIZE = 10
        val WORD = Regex("\\p{L}+")

        /** word | transcription | Ukrainian | Spanish | definition | example - one entry per line. */
        val WORDS: List<Entry> = """
            journey | /ˈdʒɜːni/ | подорож | viaje | A trip from one place to another. | Our journey began at dawn.
            abundant | /əˈbʌndənt/ | рясний | abundante | Existing in large amounts. | The garden was abundant with flowers.
            courage | /ˈkʌrɪdʒ/ | сміливість | valentía | The ability to do something that frightens you. | It took courage to speak up.
            wander | /ˈwɒndə/ | блукати | deambular | To walk without a clear purpose. | We wandered through the old town.
            glimpse | /ɡlɪmps/ | мимолітний погляд | vistazo | A brief look at something. | I caught a glimpse of the sunset.
            curious | /ˈkjʊəriəs/ | допитливий | curioso | Eager to know or learn something. | The child was curious about everything.
            genuine | /ˈdʒenjuɪn/ | справжній | genuino | Truly what it is said to be. | He gave a genuine smile.
            horizon | /həˈraɪzn/ | горизонт | horizonte | The line where the earth seems to meet the sky. | The ship disappeared over the horizon.
            patience | /ˈpeɪʃns/ | терпіння | paciencia | The ability to wait without getting annoyed. | Learning a language requires patience.
            luggage | /ˈlʌɡɪdʒ/ | багаж | equipaje | Bags and suitcases taken on a trip. | Our luggage arrived an hour late.
            itinerary | /aɪˈtɪnərəri/ | маршрут | itinerario | A planned route of a journey. | The itinerary includes three cities.
            borrow | /ˈbɒrəʊ/ | позичати | pedir prestado | To take something and promise to return it. | Can I borrow your pen?
            recipe | /ˈresəpi/ | рецепт | receta | Instructions for cooking a dish. | This recipe needs fresh basil.
            neighbour | /ˈneɪbə/ | сусід | vecino | A person living next to you. | Our neighbour waters the plants.
            schedule | /ˈʃedjuːl/ | розклад | horario | A plan of times for activities. | The train schedule changed today.
            improve | /ɪmˈpruːv/ | покращувати | mejorar | To make or become better. | Practice will improve your accent.
            reliable | /rɪˈlaɪəbl/ | надійний | fiable | Able to be trusted. | She is a reliable colleague.
            weather | /ˈweðə/ | погода | tiempo | The state of the air: sun, rain, wind. | The weather was perfect for a walk.
            knowledge | /ˈnɒlɪdʒ/ | знання | conocimiento | Information and understanding gained. | Reading broadens your knowledge.
            remember | /rɪˈmembə/ | пам'ятати | recordar | To keep something in your mind. | Remember to lock the door.
            market | /ˈmɑːkɪt/ | ринок | mercado | A place where goods are bought and sold. | We bought fruit at the market.
            healthy | /ˈhelθi/ | здоровий | sano | In good physical condition. | She keeps healthy by cycling.
            support | /səˈpɔːt/ | підтримувати | apoyar | To help or encourage someone. | Friends support each other.
            change | /tʃeɪndʒ/ | змінювати | cambiar | To make or become different. | Plans can change quickly.
        """.trimIndent().lines().map { line ->
            val field = line.split(" | ")
            Entry(
                word = field[0],
                transcription = field[1],
                ukrainian = field[2],
                spanish = field[3],
                definition = field[4],
                example = field[5]
            )
        }
    }
}
