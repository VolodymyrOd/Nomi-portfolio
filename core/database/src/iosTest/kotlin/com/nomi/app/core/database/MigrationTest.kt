package com.nomi.app.core.database

import androidx.room3.Room
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUUID
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/**
 * Upgrades a database written by the first release all the way to the current schema.
 *
 * The v1 tables are created from the DDL in `schemas/…/1.json` - frozen here because a shipped
 * schema never changes - and then opened through the real builder. Room validates the migrated
 * tables against the current entities when it opens the file, so reaching the first query at
 * all proves the three migrations add up to today's schema.
 */
class MigrationTest {
    private val path = NSTemporaryDirectory() + "nomi-migration-${NSUUID().UUIDString}.db"

    @OptIn(ExperimentalForeignApi::class)
    @AfterTest
    fun deleteDatabase() {
        listOf(path, "$path-wal", "$path-shm").forEach {
            NSFileManager.defaultManager.removeItemAtPath(it, error = null)
        }
    }

    private fun createVersion1(seed: SQLiteConnection.() -> Unit) {
        val connection = BundledSQLiteDriver().open(path)
        try {
            V1_SCHEMA.forEach(connection::execSQL)
            connection.seed()
            connection.execSQL("PRAGMA user_version = 1")
        } finally {
            connection.close()
        }
    }

    private fun SQLiteConnection.insertDeckAndCard(cardId: String) {
        execSQL(
            "INSERT OR IGNORE INTO DeckEntity VALUES " +
                "('deck', 'Travel', 'Manual', 'en', 'uk', 1000, 0, 0)"
        )
        execSQL(
            "INSERT INTO CardEntity (id, deckId, word, translation, status) VALUES " +
                "('$cardId', 'deck', '$cardId', '$cardId-uk', 'Learning')"
        )
    }

    private fun SQLiteConnection.insertSrsState(
        cardId: String,
        status: String,
        lastReviewedAt: Long,
        easyWordFront: Int,
        easyTranslationFront: Int
    ) {
        insertDeckAndCard(cardId)
        execSQL(
            "INSERT INTO CardSrsStateEntity VALUES " +
                "('$cardId', 'deck', '$status', 2.5, 1.0, 1, 0, 0, $lastReviewedAt, " +
                "$easyWordFront, $easyTranslationFront)"
        )
    }

    private fun openCurrent(): NomiDatabase =
        Room.databaseBuilder<NomiDatabase>(name = path).buildNomiDatabase(Dispatchers.Default)

    @Test
    fun aFirstReleaseDatabaseOpensWithItsContentIntact() = runTest {
        createVersion1 {
            insertDeckAndCard("gate")
            execSQL("INSERT INTO ReviewLogEntity VALUES ('log', 'gate', 'deck', 'Good', 5000, 0.0, 1.0, 2.5)")
            execSQL("INSERT INTO DeletedWordEntity VALUES ('gone', 'deck', 'ticket', 'квиток', 6000)")
        }

        val database = openCurrent()
        try {
            val deck = assertNotNull(
                database.deckDao().getDeckWithStats("deck", todayEpochDay = 0, requiredEasyDays = 2)
            )
            assertEquals("Travel", deck.deck.name)
            // Added by 2 -> 3: decks that predate per-deck modes run Simple.
            assertEquals("Simple", deck.deck.learningMode)
            assertEquals(1, deck.totalCards)
            assertEquals(listOf("gate"), database.deckDao().getCardsForDeck("deck").map { it.word })
            assertEquals(1, database.studyProgressDao().countReviewsSince(0))
            assertEquals(listOf("ticket"), database.deckDao().getAllDeletedWords())
        } finally {
            database.close()
        }
    }

    @Test
    fun existingProgressIsGrandfatheredIntoTheTwoDayRule() = runTest {
        createVersion1 {
            insertSrsState("both", "Learned", lastReviewedAt = 3 * DAY, easyWordFront = 1, easyTranslationFront = 1)
            insertSrsState("one", "Learning", lastReviewedAt = 5 * DAY, easyWordFront = 1, easyTranslationFront = 0)
            insertSrsState("none", "Learning", lastReviewedAt = 7 * DAY, easyWordFront = 0, easyTranslationFront = 0)
        }

        val database = openCurrent()
        try {
            val states = database.studyProgressDao().getAllSrsStates().associateBy { it.cardId }

            // Both directions passed under the old rule: counts as confirmed, so nothing that
            // was Learned before the upgrade stops being Learned after it.
            assertEquals(2, states.getValue("both").easyDayCount)
            assertEquals(3L, states.getValue("both").lastEasyDay)
            assertEquals("Learned", states.getValue("both").status)
            // One direction: one day in, dated from the last review.
            assertEquals(1, states.getValue("one").easyDayCount)
            assertEquals(5L, states.getValue("one").lastEasyDay)
            assertEquals(0, states.getValue("none").easyDayCount)
            assertEquals(0L, states.getValue("none").lastEasyDay)
            // Added by 1 -> 2: nobody had typed anything yet.
            assertEquals(false, states.getValue("both").typingPassed)
        } finally {
            database.close()
        }
    }

    private companion object {
        const val DAY = 86_400_000L

        val V1_SCHEMA = listOf(
            "CREATE TABLE IF NOT EXISTS `DeckEntity` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                "`sourceType` TEXT NOT NULL, `learningLanguageCode` TEXT NOT NULL, " +
                "`nativeLanguageCode` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, " +
                "`isCompleted` INTEGER NOT NULL, `isArchived` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            "CREATE TABLE IF NOT EXISTS `CardEntity` (`id` TEXT NOT NULL, `deckId` TEXT NOT NULL, " +
                "`word` TEXT NOT NULL, `translation` TEXT NOT NULL, `description` TEXT, " +
                "`pictureUrl` TEXT, `notes` TEXT, `status` TEXT NOT NULL, `nextReviewAt` INTEGER, " +
                "`transcription` TEXT, `example` TEXT, PRIMARY KEY(`id`), FOREIGN KEY(`deckId`) " +
                "REFERENCES `DeckEntity`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            "CREATE INDEX IF NOT EXISTS `index_CardEntity_deckId` ON `CardEntity` (`deckId`)",
            "CREATE TABLE IF NOT EXISTS `CardSrsStateEntity` (`cardId` TEXT NOT NULL, " +
                "`deckId` TEXT NOT NULL, `status` TEXT NOT NULL, `easeFactor` REAL NOT NULL, " +
                "`intervalDays` REAL NOT NULL, `repetitions` INTEGER NOT NULL, " +
                "`lapses` INTEGER NOT NULL, `dueAt` INTEGER NOT NULL, " +
                "`lastReviewedAt` INTEGER NOT NULL, `easyWordFront` INTEGER NOT NULL, " +
                "`easyTranslationFront` INTEGER NOT NULL, PRIMARY KEY(`cardId`), " +
                "FOREIGN KEY(`cardId`) REFERENCES `CardEntity`(`id`) ON UPDATE NO ACTION " +
                "ON DELETE CASCADE )",
            "CREATE INDEX IF NOT EXISTS `index_CardSrsStateEntity_deckId` " +
                "ON `CardSrsStateEntity` (`deckId`)",
            "CREATE TABLE IF NOT EXISTS `ReviewLogEntity` (`id` TEXT NOT NULL, " +
                "`cardId` TEXT NOT NULL, `deckId` TEXT NOT NULL, `rating` TEXT NOT NULL, " +
                "`reviewedAt` INTEGER NOT NULL, `intervalBeforeDays` REAL NOT NULL, " +
                "`intervalAfterDays` REAL NOT NULL, `easeFactorAfter` REAL NOT NULL, " +
                "PRIMARY KEY(`id`))",
            "CREATE INDEX IF NOT EXISTS `index_ReviewLogEntity_reviewedAt` " +
                "ON `ReviewLogEntity` (`reviewedAt`)",
            "CREATE INDEX IF NOT EXISTS `index_ReviewLogEntity_deckId` ON `ReviewLogEntity` (`deckId`)",
            "CREATE TABLE IF NOT EXISTS `DeletedWordEntity` (`id` TEXT NOT NULL, " +
                "`deckId` TEXT NOT NULL, `word` TEXT NOT NULL, `translation` TEXT NOT NULL, " +
                "`deletedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            "CREATE INDEX IF NOT EXISTS `index_DeletedWordEntity_word` ON `DeletedWordEntity` (`word`)",
            "CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)",
            "INSERT OR REPLACE INTO room_master_table (id,identity_hash) " +
                "VALUES(42, 'be84c3d2e8c45c9dea95a67f71c06da7')"
        )
    }
}
