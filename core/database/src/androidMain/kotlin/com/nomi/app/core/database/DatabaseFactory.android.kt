package com.nomi.app.core.database

import android.content.Context
import androidx.room3.Room
import androidx.room3.RoomDatabase
import com.nomi.app.core.database.NomiDatabase

actual class DatabaseFactory(private val context: Context) {
    actual fun createBuilder(): RoomDatabase.Builder<NomiDatabase> {
        val appContext = context.applicationContext
        return Room.databaseBuilder<NomiDatabase>(
            context = appContext,
            name = appContext.getDatabasePath("nomi.db").absolutePath
        )
    }
}
