package com.nomi.app.core.database

import androidx.room3.Room
import androidx.room3.RoomDatabase
import com.nomi.app.core.database.NomiDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

actual class DatabaseFactory {
    actual fun createBuilder(): RoomDatabase.Builder<NomiDatabase> =
        Room.databaseBuilder<NomiDatabase>(
            name = documentDirectory() + "/nomi.db"
        )

    @OptIn(ExperimentalForeignApi::class)
    private fun documentDirectory(): String {
        val documentDirectory = NSFileManager.defaultManager.URLForDirectory(
            directory = NSDocumentDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = false,
            error = null
        )
        return requireNotNull(documentDirectory?.path) { "Unable to resolve the iOS document directory" }
    }
}
