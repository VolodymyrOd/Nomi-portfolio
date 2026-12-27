package com.nomi.app.core.data.repository

import com.nomi.app.core.common.currentTimeMillis
import com.nomi.app.core.common.localEpochDay
import com.nomi.app.core.database.CardEntity
import com.nomi.app.core.database.DeckDao
import com.nomi.app.core.database.DeckEntity
import com.nomi.app.core.database.DeckWithStats
import com.nomi.app.core.database.DeletedWordEntity
import com.nomi.app.core.database.StudyProgressDao
import com.nomi.app.core.domain.repository.DeckRepository
import com.nomi.app.core.domain.study.StageQueueBuilder
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardStatus
import com.nomi.app.core.model.Deck
import com.nomi.app.core.model.DeckSource
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LearningMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Repository for decks and cards backed by Room.
 *
 * Reads are exposed as [Flow]s that re-emit whenever the underlying tables change,
 * so the database is the single source of truth. Queries and writes run on the
 * database's query context (an IO dispatcher); nothing here touches the main thread.
 */
class RoomDeckRepository(
    private val dao: DeckDao,
    private val progressDao: StudyProgressDao
) : DeckRepository {

    // ==================== Observation ====================

    // The deck figures depend on the learner's current calendar day (a word whose steps are
    // done still needs a later day's Easy). The day is read inside `flow { }` so every
    // re-subscription gets a fresh one instead of latching the day the flow was created —
    // which would go stale in the background at midnight.

    override fun observeDecks(): Flow<List<Deck>> = flow {
        emitAll(
            dao.observeDecksWithStats(localEpochDay(), StageQueueBuilder.REQUIRED_EASY_DAYS)
                .map { rows -> rows.map(::mapDeck) }
        )
    }

    override fun observeDeck(id: String): Flow<Deck?> = flow {
        emitAll(
            dao.observeDeckWithStats(id, localEpochDay(), StageQueueBuilder.REQUIRED_EASY_DAYS)
                .map { row -> row?.let(::mapDeck) }
        )
    }

    override fun observeCardsForDeck(deckId: String): Flow<List<Card>> =
        dao.observeCardsForDeck(deckId).map { cards -> cards.map(::mapCard) }

    override fun observeTotalCardsToReview(): Flow<Int> = flow {
        emitAll(dao.observeCardsToReviewCount(localEpochDay(), StageQueueBuilder.REQUIRED_EASY_DAYS))
    }

    // ==================== One-shot reads ====================

    override suspend fun getDeckById(id: String): Deck? =
        dao.getDeckWithStats(id, localEpochDay(), StageQueueBuilder.REQUIRED_EASY_DAYS)
            ?.let(::mapDeck)

    override suspend fun getAllDecks(): List<Deck> =
        dao.getDecksWithStats(localEpochDay(), StageQueueBuilder.REQUIRED_EASY_DAYS).map(::mapDeck)

    override suspend fun getCardsForDeck(deckId: String): List<Card> =
        dao.getCardsForDeck(deckId).map(::mapCard)

    override suspend fun getCardById(id: String): Card? =
        dao.getCardById(id)?.let(::mapCard)

    override suspend fun getCardsToStudyToday(): List<Card> =
        dao.getCardsToStudyToday(localEpochDay(), StageQueueBuilder.REQUIRED_EASY_DAYS)
            .map(::mapCard)

    override suspend fun getUnlearnedCards(): List<Card> =
        dao.getUnlearnedCards().map(::mapCard)

    override suspend fun getExistingWords(): Set<String> = buildSet {
        dao.getAllCardWords().mapTo(this) { it.trim().lowercase() }
        dao.getAllDeletedWords().mapTo(this) { it.trim().lowercase() }
    }

    // ==================== Deck writes ====================

    override suspend fun insertDeck(deck: Deck) =
        dao.insertDeck(deck.toCreatedEntity())

    override suspend fun createDeckWithCards(deck: Deck, cards: List<Card>) =
        dao.insertDeckWithCards(deck.toCreatedEntity(), cards.map { it.toEntity() })

    override suspend fun setDeckLearningMode(deckId: String, mode: LearningMode) =
        progressDao.changeDeckLearningMode(
            deckId,
            mode.name,
            requireTyping = mode.requiresTyping,
            requiredEasyDays = StageQueueBuilder.REQUIRED_EASY_DAYS
        )

    override suspend fun hasProgress(deckId: String): Boolean =
        progressDao.countSrsStatesForDeck(deckId) > 0

    override suspend fun resetDeckProgress(deckId: String) =
        progressDao.resetDeckProgress(deckId)

    override suspend fun resetAllProgress() =
        progressDao.resetAllProgress()

    override suspend fun updateDeck(deck: Deck) =
        dao.updateDeck(
            name = deck.name,
            sourceType = deck.sourceType.name,
            learningLanguageCode = deck.learningLanguage.code,
            nativeLanguageCode = deck.nativeLanguage.code,
            isCompleted = deck.isCompleted,
            id = deck.id
        )

    override suspend fun setDeckArchived(id: String, archived: Boolean) =
        dao.setDeckArchived(archived = archived, id = id)

    override suspend fun isDeckFullyLearned(deckId: String): Boolean {
        val total = dao.getCardCountForDeck(deckId)
        return total > 0 && dao.getLearnedCardsCount(deckId) == total
    }

    override suspend fun deleteDeck(id: String) =
        dao.deleteDeckWithCards(id)

    // ==================== Card writes ====================

    override suspend fun insertCard(card: Card) =
        dao.insertCard(card.toEntity())

    override suspend fun insertCards(cards: List<Card>) =
        dao.insertCards(cards.map { it.toEntity() })

    override suspend fun updateCard(card: Card) =
        dao.updateCard(card.toEntity())

    override suspend fun updateCardStatus(cardId: String, status: CardStatus, nextReviewAt: Long?) =
        progressDao.updateCardStatus(
            status = status.name,
            nextReviewAt = nextReviewAt,
            id = cardId
        )

    override suspend fun deleteCard(id: String) =
        dao.deleteCard(id)

    @OptIn(ExperimentalUuidApi::class)
    override suspend fun deleteCardsAndArchiveWords(cards: List<Card>) {
        val now = currentTimeMillis()
        dao.deleteCardsArchivingWords(
            deletedWords = cards.map { card ->
                DeletedWordEntity(
                    id = Uuid.random().toString(),
                    deckId = card.deckId,
                    word = card.word,
                    translation = card.translation,
                    deletedAt = now
                )
            },
            cardIds = cards.map { it.id }
        )
    }

    // ==================== Helpers ====================

    // A freshly created deck snapshots the learning mode chosen at creation (which itself
    // defaults to the app-wide setting); the learner can change it per deck afterward
    // (see [setDeckLearningMode]).
    private fun Deck.toCreatedEntity() = DeckEntity(
        id = id,
        name = name,
        sourceType = sourceType.name,
        learningLanguageCode = learningLanguage.code,
        nativeLanguageCode = nativeLanguage.code,
        createdAt = if (createdAt > 0) createdAt else currentTimeMillis(),
        isCompleted = isCompleted,
        isArchived = isArchived,
        learningMode = learningMode.name
    )

    private fun Card.toEntity() = CardEntity(
        id = id,
        deckId = deckId,
        word = word,
        translation = translation,
        description = description,
        pictureUrl = pictureUrl,
        notes = notes,
        status = status.name,
        nextReviewAt = nextReviewAt,
        transcription = transcription,
        example = example,
    )

    private fun mapDeck(row: DeckWithStats): Deck {
        val total = row.totalCards
        val learned = row.learnedCount
        // Stage-based progress: each word contributes stepsPerWord steps (both card
        // directions, plus typing in Hard mode, plus the Easy-on-a-second-day
        // confirmation); the percent is completed steps over all steps, so half of one
        // stage moves the bar proportionally. The mode is the deck's own, so changing the
        // app-wide default never reshuffles existing decks.
        val mode = LearningMode.entries.find { it.name == row.deck.learningMode }
            ?: LearningMode.Simple
        val doneSteps = row.wordFrontPassedCount + row.translationFrontPassedCount +
            (if (mode.requiresTyping) row.typingPassedCount else 0) +
            row.confirmedCount
        return Deck(
            id = row.deck.id,
            name = row.deck.name,
            // Not `total - learned`: a word waiting for tomorrow's confirming Easy is not
            // learned yet, but there is nothing to study about it today either.
            cardsToReview = row.pendingTodayCount,
            totalCards = total,
            learnedCards = learned,
            progressPercent = if (total > 0) (doneSteps * 100) / (total * mode.stepsPerWord) else 0,
            sourceType = DeckSource.entries.find { it.name == row.deck.sourceType } ?: DeckSource.Manual,
            learningLanguage = Language.all.find { it.code == row.deck.learningLanguageCode } ?: Language.English,
            nativeLanguage = Language.all.find { it.code == row.deck.nativeLanguageCode } ?: Language.Ukrainian,
            learningMode = mode,
            createdAt = row.deck.createdAt,
            isCompleted = row.deck.isCompleted,
            isArchived = row.deck.isArchived
        )
    }

    private fun mapCard(entity: CardEntity): Card = Card(
        id = entity.id,
        deckId = entity.deckId,
        word = entity.word,
        transcription = entity.transcription,
        translation = entity.translation,
        description = entity.description,
        example = entity.example,
        pictureUrl = entity.pictureUrl,
        notes = entity.notes,
        status = CardStatus.entries.find { it.name == entity.status } ?: CardStatus.New,
        nextReviewAt = entity.nextReviewAt
    )
}
