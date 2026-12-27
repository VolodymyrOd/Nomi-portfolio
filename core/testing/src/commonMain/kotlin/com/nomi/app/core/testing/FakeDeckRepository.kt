package com.nomi.app.core.testing

import com.nomi.app.core.domain.repository.DeckRepository
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardStatus
import com.nomi.app.core.model.Deck
import com.nomi.app.core.model.LearningMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * In-memory decks and cards. Derived deck figures (totals, progress) are not recomputed here —
 * tests that need them set them on the [Deck] they insert.
 */
@Suppress("TooManyFunctions") // one per contract method
class FakeDeckRepository : DeckRepository {
    private val decks = MutableStateFlow<List<Deck>>(emptyList())
    private val cards = MutableStateFlow<List<Card>>(emptyList())
    private val deletedWords = mutableSetOf<String>()

    /** Deck ids passed to [resetDeckProgress], in call order. */
    val resetDeckIds = mutableListOf<String>()
    var resetAllCount = 0
        private set

    val currentDecks: List<Deck> get() = decks.value
    val currentCards: List<Card> get() = cards.value

    override fun observeDecks(): Flow<List<Deck>> = decks

    override fun observeDeck(id: String): Flow<Deck?> = decks.map { all -> all.find { it.id == id } }

    override fun observeCardsForDeck(deckId: String): Flow<List<Card>> =
        cards.map { all -> all.filter { it.deckId == deckId } }

    override fun observeTotalCardsToReview(): Flow<Int> =
        cards.map { all -> all.count { it.status != CardStatus.Learned && !isArchived(it.deckId) } }

    override suspend fun getDeckById(id: String): Deck? = decks.value.find { it.id == id }

    override suspend fun getAllDecks(): List<Deck> = decks.value

    override suspend fun getCardsForDeck(deckId: String): List<Card> =
        cards.value.filter { it.deckId == deckId }

    override suspend fun getCardById(id: String): Card? = cards.value.find { it.id == id }

    override suspend fun getCardsToStudyToday(): List<Card> = getUnlearnedCards()

    override suspend fun getUnlearnedCards(): List<Card> =
        cards.value.filter { it.status != CardStatus.Learned && !isArchived(it.deckId) }

    override suspend fun getExistingWords(): Set<String> =
        cards.value.mapTo(mutableSetOf()) { it.word.trim().lowercase() } + deletedWords

    override suspend fun insertDeck(deck: Deck) {
        decks.value += deck
    }

    override suspend fun createDeckWithCards(deck: Deck, cards: List<Card>) {
        insertDeck(deck)
        insertCards(cards)
    }

    override suspend fun setDeckLearningMode(deckId: String, mode: LearningMode) =
        updateDeckWhere(deckId) { it.copy(learningMode = mode) }

    override suspend fun hasProgress(deckId: String): Boolean =
        cards.value.any { it.deckId == deckId && it.status != CardStatus.New }

    override suspend fun resetDeckProgress(deckId: String) {
        resetDeckIds += deckId
        cards.value = cards.value.map {
            if (it.deckId == deckId) it.copy(status = CardStatus.New, nextReviewAt = null) else it
        }
    }

    override suspend fun resetAllProgress() {
        resetAllCount++
        cards.value = cards.value.map { it.copy(status = CardStatus.New, nextReviewAt = null) }
    }

    override suspend fun updateDeck(deck: Deck) = updateDeckWhere(deck.id) { deck }

    override suspend fun setDeckArchived(id: String, archived: Boolean) =
        updateDeckWhere(id) { it.copy(isArchived = archived) }

    override suspend fun isDeckFullyLearned(deckId: String): Boolean {
        val deckCards = cards.value.filter { it.deckId == deckId }
        return deckCards.isNotEmpty() && deckCards.all { it.status == CardStatus.Learned }
    }

    override suspend fun deleteDeck(id: String) {
        decks.value = decks.value.filterNot { it.id == id }
        cards.value = cards.value.filterNot { it.deckId == id }
    }

    override suspend fun insertCard(card: Card) {
        cards.value += card
    }

    override suspend fun insertCards(cards: List<Card>) {
        this.cards.value += cards
    }

    override suspend fun updateCard(card: Card) {
        cards.value = cards.value.map { if (it.id == card.id) card else it }
    }

    override suspend fun updateCardStatus(cardId: String, status: CardStatus, nextReviewAt: Long?) {
        cards.value = cards.value.map {
            if (it.id == cardId) it.copy(status = status, nextReviewAt = nextReviewAt) else it
        }
    }

    override suspend fun deleteCard(id: String) {
        cards.value = cards.value.filterNot { it.id == id }
    }

    override suspend fun deleteCardsAndArchiveWords(cards: List<Card>) {
        deletedWords += cards.map { it.word.trim().lowercase() }
        val ids = cards.mapTo(mutableSetOf()) { it.id }
        this.cards.value = this.cards.value.filterNot { it.id in ids }
    }

    private fun isArchived(deckId: String): Boolean =
        decks.value.find { it.id == deckId }?.isArchived == true

    private fun updateDeckWhere(id: String, transform: (Deck) -> Deck) {
        decks.value = decks.value.map { if (it.id == id) transform(it) else it }
    }
}
