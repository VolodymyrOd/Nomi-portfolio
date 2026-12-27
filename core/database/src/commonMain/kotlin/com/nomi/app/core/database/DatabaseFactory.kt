package com.nomi.app.core.database

import androidx.room3.RoomDatabase
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.CoroutineDispatcher

/** Supplies a platform-configured [RoomDatabase.Builder] pointing at the app's database file. */
expect class DatabaseFactory {
    fun createBuilder(): RoomDatabase.Builder<NomiDatabase>
}

// v2: per-word typing-stage progress for Hard learning mode.
private val MIGRATION_1_2 = object : Migration(1, 2) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE CardSrsStateEntity ADD COLUMN typingPassed INTEGER NOT NULL DEFAULT 0"
        )
    }
}

// v3: per-deck learning mode. Existing decks default to Simple; the learner can
// change each deck's mode individually, which recomputes only that deck's statuses.
private val MIGRATION_2_3 = object : Migration(2, 3) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE DeckEntity ADD COLUMN learningMode TEXT NOT NULL DEFAULT 'Simple'"
        )
    }
}

// v4: a word counts as learned only after Easy on two different calendar days. Existing
// progress is grandfathered — anything that already passed both directions under the old
// rule counts as confirmed — so no learner loses a learned word on upgrade.
private val MIGRATION_3_4 = object : Migration(3, 4) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE CardSrsStateEntity ADD COLUMN easyDayCount INTEGER NOT NULL DEFAULT 0"
        )
        connection.execSQL(
            "ALTER TABLE CardSrsStateEntity ADD COLUMN lastEasyDay INTEGER NOT NULL DEFAULT 0"
        )
        // Both directions passed (which every Learned row satisfies) → two days; one
        // direction → one day, dated from the last review so a card touched today waits
        // until tomorrow while an older one can be confirmed straight away. Dividing
        // millis by a day gives a UTC day, off by at most one from the learner's local
        // day; every migrated row is in the past and the value is only ever compared as
        // "strictly before today", so the approximation is harmless and keeps time zones
        // out of the migration.
        connection.execSQL(
            """
            UPDATE CardSrsStateEntity SET
                easyDayCount = CASE
                    WHEN easyWordFront = 1 AND easyTranslationFront = 1 THEN 2
                    WHEN easyWordFront = 1 OR easyTranslationFront = 1 THEN 1
                    ELSE 0 END,
                lastEasyDay = CASE
                    WHEN easyWordFront = 1 OR easyTranslationFront = 1
                    THEN lastReviewedAt / 86400000
                    ELSE 0 END
            """
        )
    }
}

/** Every schema step since the first release, in order. */
private val ALL_MIGRATIONS = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)

fun DatabaseFactory.createDatabase(queryDispatcher: CoroutineDispatcher): NomiDatabase =
    createBuilder().buildNomiDatabase(queryDispatcher)

/**
 * Finishes a builder the way the app needs it: bundled SQLite, every migration, and
 * foreign keys switched on. Separate from [createDatabase] so tests can apply the same
 * configuration to an in-memory or temporary database.
 */
fun RoomDatabase.Builder<NomiDatabase>.buildNomiDatabase(queryDispatcher: CoroutineDispatcher): NomiDatabase =
    setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(queryDispatcher)
        .addMigrations(*ALL_MIGRATIONS)
        .addCallback(object : RoomDatabase.Callback() {
            override suspend fun onOpen(connection: SQLiteConnection) {
                // SQLite disables foreign-key enforcement per connection by default;
                // without this the schema's ON DELETE CASCADE never fires.
                connection.execSQL("PRAGMA foreign_keys = ON")
            }
        })
        .build()
