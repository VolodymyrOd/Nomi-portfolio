package com.nomi.app.core.domain.study

import com.nomi.app.core.domain.study.StudySession
import com.nomi.app.core.model.Card
import com.nomi.app.core.model.CardRating
import com.nomi.app.core.model.ResolvedCardFront
import com.nomi.app.core.model.StudyItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StudySessionTest {

    private fun item(id: String, front: ResolvedCardFront = ResolvedCardFront.Word) =
        StudyItem(Card(id = id, deckId = "deck", word = id, translation = "t-$id"), front)

    private val session = StudySession(listOf(item("a"), item("b"), item("c")))

    @Test
    fun goodAdvancesToNextItem() {
        val next = session.rate(CardRating.Good)

        assertEquals("b", next.currentItem?.card?.id)
        assertEquals(1, next.cardsStudied)
    }

    @Test
    fun easyAdvancesToNextItem() {
        val next = session.rate(CardRating.Easy)

        assertEquals("b", next.currentItem?.card?.id)
    }

    @Test
    fun againRequeuesCurrentItemAtTheEnd() {
        val next = session.rate(CardRating.Again)

        assertEquals(listOf("b", "c", "a"), next.items.map { it.card.id })
        assertEquals("b", next.currentItem?.card?.id)
        assertEquals(1, next.cardsStudied)
    }

    @Test
    fun sameCardCanAppearOncePerDirection() {
        val twoDirections = StudySession(
            listOf(item("a", ResolvedCardFront.Word), item("a", ResolvedCardFront.Translation))
        )

        val next = twoDirections.rate(CardRating.Easy)

        assertEquals("a", next.currentItem?.card?.id)
        assertEquals(ResolvedCardFront.Translation, next.currentItem?.front)
    }

    @Test
    fun sessionCompletesAfterRatingEveryItem() {
        var current = session
        repeat(3) { current = current.rate(CardRating.Easy) }

        assertNull(current.currentItem)
        assertEquals(0, current.remainingCards)
        assertEquals(3, current.cardsStudied)
    }

    @Test
    fun againItemComesBackUntilRatedGoodOrEasy() {
        var current = StudySession(listOf(item("a")))

        current = current.rate(CardRating.Again)
        assertEquals("a", current.currentItem?.card?.id)

        val done = current.rate(CardRating.Easy)
        assertNull(done.currentItem)
    }

    @Test
    fun ratingAnEmptySessionIsANoOp() {
        val next = StudySession().rate(CardRating.Good)

        assertEquals(0, next.cardsStudied)
    }
}
