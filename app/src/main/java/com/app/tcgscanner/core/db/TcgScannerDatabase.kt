package com.app.tcgscanner.core.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CachedCardEntity::class,
        CollectionCardEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class TcgScannerDatabase : RoomDatabase() {
    abstract fun cachedCardDao(): CachedCardDao
    abstract fun collectionCardDao(): CollectionCardDao

    companion object {
        private const val DATABASE_NAME = "tcgscanner.db"

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `collection_cards` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `cardId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `setId` TEXT NOT NULL,
                        `setName` TEXT NOT NULL,
                        `localId` TEXT NOT NULL,
                        `imageLowUrl` TEXT,
                        `imageHighUrl` TEXT,
                        `condition` TEXT NOT NULL,
                        `addedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_collection_cards_cardId` ON `collection_cards` (`cardId`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_collection_cards_addedAtMs` ON `collection_cards` (`addedAtMs`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_collection_cards_setId` ON `collection_cards` (`setId`)",
                )
            }
        }

        @Volatile
        private var instance: TcgScannerDatabase? = null

        fun getInstance(context: Context): TcgScannerDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TcgScannerDatabase::class.java,
                    DATABASE_NAME,
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
