package com.app.tcgscanner.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CachedCardEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class TcgScannerDatabase : RoomDatabase() {
    abstract fun cachedCardDao(): CachedCardDao

    companion object {
        private const val DATABASE_NAME = "tcgscanner.db"

        @Volatile
        private var instance: TcgScannerDatabase? = null

        fun getInstance(context: Context): TcgScannerDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TcgScannerDatabase::class.java,
                    DATABASE_NAME,
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
