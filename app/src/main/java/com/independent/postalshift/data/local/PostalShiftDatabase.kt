package com.independent.postalshift.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ShiftEntryEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class PostalShiftDatabase : RoomDatabase() {
    abstract fun shiftEntryDao(): ShiftEntryDao

    companion object {
        private const val DB_NAME = "postal_shift_calendar.db"

        @Volatile
        private var INSTANCE: PostalShiftDatabase? = null

        fun getInstance(context: Context): PostalShiftDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                PostalShiftDatabase::class.java,
                DB_NAME,
            ).build().also { INSTANCE = it }
        }
    }
}
