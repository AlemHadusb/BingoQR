package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [RegisteredCardEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class BingoDatabase : RoomDatabase() {
  abstract fun registeredCardDao(): RegisteredCardDao

  companion object {
    @Volatile
    private var INSTANCE: BingoDatabase? = null

    fun getInstance(context: Context): BingoDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                BingoDatabase::class.java,
                "bingo_guard_qr.db",
              )
              .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
