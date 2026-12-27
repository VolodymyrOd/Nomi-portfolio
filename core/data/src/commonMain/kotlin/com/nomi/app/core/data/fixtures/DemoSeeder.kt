package com.nomi.app.core.data.fixtures

import com.nomi.app.core.common.KmpLogger
import com.nomi.app.core.common.currentTimeMillis
import com.nomi.app.core.common.localEpochDay
import com.nomi.app.core.database.CardEntity
import com.nomi.app.core.database.CardSrsStateEntity
import com.nomi.app.core.database.DeckEntity
import com.nomi.app.core.database.NomiDatabase
import com.nomi.app.core.database.ReviewLogEntity
import com.nomi.app.core.domain.repository.SettingsRepository
import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.DeckSource
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LearningMode
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.random.Random
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * TEMPORARY, screenshots-only: populates the database with realistic-looking demo
 * content (decks, cards, SRS progress, a two-week review history) so App Store
 * screenshots don't show an empty app. Not used in production.
 *
 * Delete this file and its single call site in `MainViewController.kt`
 * (`shared/src/iosMain/kotlin/com/nomi/app/MainViewController.kt`) once screenshots
 * are done.
 */
object DemoSeeder {

    private const val DAY_MS = 24 * 60 * 60 * 1000L

    private data class SeedCard(
        val word: String,
        val transcription: String,
        val translation: String,
        val example: String
    )

    private data class SeedDeck(
        val name: String,
        val learningLanguage: Language,
        val source: DeckSource,
        val learningMode: LearningMode,
        val cards: List<SeedCard>,
        val learnedCount: Int,
        val learningCount: Int,
        val ageDays: Long,
        val completed: Boolean = false
    )

    /** Never lets a seeding failure crash the app; this is throwaway screenshot tooling. */
    suspend fun seedIfNeeded(database: NomiDatabase, settings: SettingsRepository) {
        try {
            seedInternal(database, settings)
        } catch (e: Exception) {
            KmpLogger.d("DemoSeeder", "seeding failed: ${e.message}")
        }
    }

    @OptIn(ExperimentalUuidApi::class)
    private suspend fun seedInternal(database: NomiDatabase, settings: SettingsRepository) {
        val dao = database.deckDao()
        val progressDao = database.studyProgressDao()
        if (dao.countDecks() > 0) return

        settings.onboardingCompleted = true
        settings.nativeLanguage = Language.Ukrainian
        settings.dailyTarget = 40

        val now = currentTimeMillis()
        val decks = seedDecks()
        val studiedPool = mutableListOf<Pair<String, String>>() // cardId to deckId

        for (deckSeed in decks) {
            val deckId = Uuid.random().toString()
            val cardEntities = mutableListOf<CardEntity>()
            val srsStates = mutableListOf<CardSrsStateEntity>()

            deckSeed.cards.forEachIndexed { index, seedCard ->
                val cardId = Uuid.random().toString()
                val isLearned = index < deckSeed.learnedCount
                val isLearning = !isLearned && index < deckSeed.learnedCount + deckSeed.learningCount
                val dueAt = when {
                    isLearned -> now + Random.nextLong(14, 40) * DAY_MS
                    isLearning -> now + Random.nextLong(0, 3) * DAY_MS
                    else -> null
                }

                cardEntities += CardEntity(
                    id = cardId,
                    deckId = deckId,
                    word = seedCard.word,
                    translation = seedCard.translation,
                    description = null,
                    pictureUrl = null,
                    notes = null,
                    status = if (isLearned) "Learned" else if (isLearning) "Learning" else "New",
                    nextReviewAt = dueAt,
                    transcription = seedCard.transcription,
                    example = seedCard.example
                )

                if (isLearned || isLearning) {
                    studiedPool += cardId to deckId
                    val easyWordFront = isLearned || Random.nextBoolean()
                    val easyTranslationFront = isLearned || Random.nextBoolean()
                    val lastReviewedAt = now - Random.nextLong(0, 3) * DAY_MS
                    srsStates += CardSrsStateEntity(
                        cardId = cardId,
                        deckId = deckId,
                        status = if (isLearned) "Learned" else "Learning",
                        easeFactor = 2.3 + Random.nextDouble(0.0, 0.6),
                        intervalDays = if (isLearned) Random.nextDouble(14.0, 40.0) else Random.nextDouble(1.0, 4.0),
                        repetitions = if (isLearned) Random.nextInt(4, 7) else Random.nextInt(1, 3),
                        lapses = Random.nextInt(0, 2),
                        dueAt = requireNotNull(dueAt),
                        lastReviewedAt = lastReviewedAt,
                        easyWordFront = easyWordFront,
                        easyTranslationFront = easyTranslationFront,
                        typingPassed = isLearned && deckSeed.learningMode == LearningMode.Hard,
                        // A seeded "Learned" word must satisfy the two-different-days rule, or
                        // the next learning-mode change would demote it back to Learning.
                        easyDayCount = when {
                            easyWordFront && easyTranslationFront -> 2
                            easyWordFront || easyTranslationFront -> 1
                            else -> 0
                        },
                        lastEasyDay = localEpochDay(lastReviewedAt)
                    )
                }
            }

            dao.insertDeckWithCards(
                DeckEntity(
                    id = deckId,
                    name = deckSeed.name,
                    sourceType = deckSeed.source.name,
                    learningLanguageCode = deckSeed.learningLanguage.code,
                    nativeLanguageCode = Language.Ukrainian.code,
                    createdAt = now - deckSeed.ageDays * DAY_MS,
                    isCompleted = deckSeed.completed,
                    isArchived = false,
                    learningMode = deckSeed.learningMode.name
                ),
                cardEntities
            )
            srsStates.forEach { progressDao.upsertSrsState(it) }
        }

        seedReviewHistory(progressDao, studiedPool, now)
    }

    /** 14 consecutive days of review activity so the streak, activity chart and retention look real. */
    @OptIn(ExperimentalUuidApi::class)
    private suspend fun seedReviewHistory(
        dao: com.nomi.app.core.database.StudyProgressDao,
        studiedPool: List<Pair<String, String>>,
        now: Long
    ) {
        if (studiedPool.isEmpty()) return
        val timeZone = TimeZone.currentSystemDefault()
        val today = Instant.fromEpochMilliseconds(now).toLocalDateTime(timeZone).date
        val ratingPool = buildList {
            repeat(40) { add(CardRating.Easy) }
            repeat(45) { add(CardRating.Good) }
            repeat(15) { add(CardRating.Again) }
        }

        for (daysAgo in 13 downTo 0) {
            val date = today.minus(daysAgo, DateTimeUnit.DAY)
            val dayStart = date.atStartOfDayIn(timeZone).toEpochMilliseconds()
            val lateBound = if (daysAgo == 0) (now - dayStart).coerceIn(0, 22 * 3600_000L) else 22 * 3600_000L
            val earlyBound = (8 * 3600_000L).coerceAtMost(lateBound)

            repeat(Random.nextInt(6, 20)) {
                val (cardId, deckId) = studiedPool.random()
                val rating = ratingPool.random()
                val intervalBefore = Random.nextDouble(1.0, 20.0)
                val intervalAfter = intervalBefore * when (rating) {
                    CardRating.Again -> 1.0
                    CardRating.Good -> 1.5
                    CardRating.Easy -> 2.2
                }
                dao.insertReviewLog(
                    ReviewLogEntity(
                        id = Uuid.random().toString(),
                        cardId = cardId,
                        deckId = deckId,
                        rating = rating.name,
                        reviewedAt = dayStart + Random.nextLong(earlyBound, lateBound + 1),
                        intervalBeforeDays = intervalBefore,
                        intervalAfterDays = intervalAfter,
                        easeFactorAfter = 2.3 + Random.nextDouble(0.0, 0.6)
                    )
                )
            }
        }
    }

    private fun seedDecks(): List<SeedDeck> = listOf(
        SeedDeck(
            name = "English Essentials",
            learningLanguage = Language.English,
            source = DeckSource.LevelPreset,
            learningMode = LearningMode.Simple,
            ageDays = 30,
            learnedCount = 10,
            learningCount = 8,
            cards = listOf(
                SeedCard("abundant", "/əˈbʌndənt/", "рясний", "The garden was abundant with flowers."),
                SeedCard("journey", "/ˈdʒɜːni/", "подорож", "Our journey began at dawn."),
                SeedCard("gratitude", "/ˈɡrætɪtjuːd/", "вдячність", "She expressed her gratitude with a smile."),
                SeedCard("courage", "/ˈkʌrɪdʒ/", "сміливість", "It took courage to speak up."),
                SeedCard("wander", "/ˈwɒndər/", "блукати", "We wandered through the old town."),
                SeedCard("glimpse", "/ɡlɪmps/", "швидкий погляд", "I caught a glimpse of the sunset."),
                SeedCard("remarkable", "/rɪˈmɑːkəbl/", "визначний", "It was a remarkable achievement."),
                SeedCard("curious", "/ˈkjʊəriəs/", "допитливий", "The child was curious about everything."),
                SeedCard("embrace", "/ɪmˈbreɪs/", "приймати", "She learned to embrace change."),
                SeedCard("flourish", "/ˈflʌrɪʃ/", "процвітати", "The business began to flourish."),
                SeedCard("genuine", "/ˈdʒenjuɪn/", "справжній", "He gave a genuine smile."),
                SeedCard("horizon", "/həˈraɪzn/", "горизонт", "The ship disappeared over the horizon."),
                SeedCard("inspire", "/ɪnˈspaɪər/", "надихати", "Her story continues to inspire many."),
                SeedCard("loyalty", "/ˈlɔɪəlti/", "вірність", "Loyalty is important in friendship."),
                SeedCard("mystery", "/ˈmɪstəri/", "таємниця", "The old house was full of mystery."),
                SeedCard("nurture", "/ˈnɜːtʃər/", "плекати", "Parents nurture their children's talents."),
                SeedCard("optimism", "/ˈɒptɪmɪzəm/", "оптимізм", "She faced the future with optimism."),
                SeedCard("patience", "/ˈpeɪʃns/", "терпіння", "Learning a language requires patience."),
                SeedCard("resilient", "/rɪˈzɪliənt/", "стійкий", "The community proved resilient after the storm."),
                SeedCard("serenity", "/səˈrenəti/", "спокій", "The lake offered a sense of serenity."),
                SeedCard("thrive", "/θraɪv/", "розвиватися", "Plants thrive in sunlight."),
                SeedCard("vivid", "/ˈvɪvɪd/", "яскравий", "She had a vivid imagination."),
                SeedCard("wisdom", "/ˈwɪzdəm/", "мудрість", "Age brings wisdom."),
                SeedCard("zeal", "/ziːl/", "запал", "He worked with great zeal.")
            )
        ),
        SeedDeck(
            name = "Spanish for Travel",
            learningLanguage = Language.Spanish,
            source = DeckSource.AIGenerated,
            learningMode = LearningMode.Simple,
            ageDays = 6,
            learnedCount = 3,
            learningCount = 7,
            cards = listOf(
                SeedCard("hola", "/ˈola/", "привіт", "¡Hola! ¿Cómo estás?"),
                SeedCard("gracias", "/ˈɡɾasjas/", "дякую", "Muchas gracias por tu ayuda."),
                SeedCard("aeropuerto", "/aeɾoˈpweɾto/", "аеропорт", "El aeropuerto está muy lejos."),
                SeedCard("equipaje", "/ekiˈpaxe/", "багаж", "¿Dónde recojo mi equipaje?"),
                SeedCard("reserva", "/reˈseɾβa/", "бронювання", "Tengo una reserva para dos noches."),
                SeedCard("playa", "/ˈplaʝa/", "пляж", "Vamos a la playa mañana."),
                SeedCard("mapa", "/ˈmapa/", "карта", "Necesito un mapa de la ciudad."),
                SeedCard("restaurante", "/restauˈɾante/", "ресторан", "Este restaurante es excelente."),
                SeedCard("cuenta", "/ˈkwenta/", "рахунок", "La cuenta, por favor."),
                SeedCard("tren", "/tɾen/", "потяг", "El tren sale a las nueve."),
                SeedCard("billete", "/biˈʎete/", "квиток", "¿Cuánto cuesta el billete?"),
                SeedCard("hotel", "/oˈtel/", "готель", "El hotel está en el centro."),
                SeedCard("taxi", "/ˈtaksi/", "таксі", "Llamamos a un taxi."),
                SeedCard("pasaporte", "/pasaˈpoɾte/", "паспорт", "No olvides tu pasaporte."),
                SeedCard("calle", "/ˈkaʎe/", "вулиця", "La tienda está en esta calle."),
                SeedCard("ciudad", "/θjuˈðað/", "місто", "Madrid es una ciudad hermosa.")
            )
        ),
        SeedDeck(
            name = "German Basics",
            learningLanguage = Language.German,
            source = DeckSource.Manual,
            learningMode = LearningMode.Simple,
            ageDays = 18,
            learnedCount = 4,
            learningCount = 4,
            cards = listOf(
                SeedCard("Willkommen", "/vɪlˈkɔmən/", "ласкаво просимо", "Willkommen in Berlin!"),
                SeedCard("Danke", "/ˈdaŋkə/", "дякую", "Danke für deine Hilfe."),
                SeedCard("Bahnhof", "/ˈbaːnhoːf/", "вокзал", "Der Bahnhof ist gleich um die Ecke."),
                SeedCard("Freund", "/frɔʏnt/", "друг", "Er ist mein bester Freund."),
                SeedCard("Wetter", "/ˈvɛtɐ/", "погода", "Das Wetter ist heute schön."),
                SeedCard("Arbeit", "/ˈaʁbaɪt/", "робота", "Sie hat viel Arbeit."),
                SeedCard("Familie", "/faˈmiːli̯ə/", "сім'я", "Meine Familie wohnt in München."),
                SeedCard("Straße", "/ˈʃtʁaːsə/", "вулиця", "Die Straße ist sehr laut."),
                SeedCard("Wasser", "/ˈvasɐ/", "вода", "Kann ich bitte ein Wasser haben?"),
                SeedCard("Zeit", "/tsaɪt/", "час", "Ich habe keine Zeit."),
                SeedCard("Schule", "/ˈʃuːlə/", "школа", "Die Kinder gehen zur Schule."),
                SeedCard("Liebe", "/ˈliːbə/", "любов", "Liebe macht das Leben schön.")
            )
        ),
        SeedDeck(
            name = "French Everyday Phrases",
            learningLanguage = Language.French,
            source = DeckSource.PhotoImport,
            learningMode = LearningMode.Simple,
            ageDays = 10,
            learnedCount = 2,
            learningCount = 8,
            cards = listOf(
                SeedCard("bonjour", "/bɔ̃ʒuʁ/", "доброго дня", "Bonjour, comment ça va?"),
                SeedCard("merci", "/mɛʁsi/", "дякую", "Merci beaucoup pour tout."),
                SeedCard("boulangerie", "/bulɑ̃ʒʁi/", "пекарня", "La boulangerie sent bon."),
                SeedCard("voiture", "/vwatyʁ/", "автомобіль", "Ma voiture est garée dehors."),
                SeedCard("addition", "/adisjɔ̃/", "рахунок", "L'addition, s'il vous plaît."),
                SeedCard("marché", "/maʁʃe/", "ринок", "On va au marché ce matin."),
                SeedCard("musée", "/myze/", "музей", "Le musée ferme à dix-huit heures."),
                SeedCard("chambre", "/ʃɑ̃bʁ/", "кімната", "La chambre donne sur la mer."),
                SeedCard("quartier", "/kaʁtje/", "квартал", "J'aime bien ce quartier."),
                SeedCard("billet", "/bijɛ/", "квиток", "Où puis-je acheter un billet?"),
                SeedCard("plage", "/plaʒ/", "пляж", "La plage est magnifique."),
                SeedCard("valise", "/valiz/", "валіза", "Ma valise est trop lourde."),
                SeedCard("amitié", "/amitje/", "дружба", "L'amitié est précieuse."),
                SeedCard("voyage", "/vwajaʒ/", "подорож", "Bon voyage!")
            )
        ),
        SeedDeck(
            name = "Italian Words",
            learningLanguage = Language.Italian,
            source = DeckSource.TextImport,
            learningMode = LearningMode.Hard,
            ageDays = 25,
            learnedCount = 10,
            learningCount = 0,
            completed = true,
            cards = listOf(
                SeedCard("ciao", "/ˈtʃaːo/", "привіт", "Ciao, a domani!"),
                SeedCard("grazie", "/ˈɡrattsje/", "дякую", "Grazie mille!"),
                SeedCard("famiglia", "/faˈmiʎʎa/", "сім'я", "La famiglia è importante."),
                SeedCard("amore", "/aˈmoːre/", "кохання", "L'amore vince tutto."),
                SeedCard("cucina", "/kuˈtʃiːna/", "кухня", "La cucina italiana è famosa."),
                SeedCard("piazza", "/ˈpjattsa/", "площа", "Ci vediamo in piazza."),
                SeedCard("viaggio", "/ˈvjaddʒo/", "подорож", "Buon viaggio!"),
                SeedCard("amico", "/aˈmiːko/", "друг", "È il mio migliore amico."),
                SeedCard("bellissimo", "/belˈlissimo/", "прекрасний", "Che tramonto bellissimo!"),
                SeedCard("felicità", "/felitʃiˈta/", "щастя", "La felicità è semplice.")
            )
        )
    )
}
