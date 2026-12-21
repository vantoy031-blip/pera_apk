package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PersonEntity::class,
        TransactionEntity::class,
        AuditLogEntity::class,
        ReminderEntity::class,
        DebtCardHistoryEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class ParaDatabase : RoomDatabase() {
    abstract fun personDao(): PersonDao
    abstract fun transactionDao(): TransactionDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun reminderDao(): ReminderDao
    abstract fun debtCardHistoryDao(): DebtCardHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: ParaDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `debt_card_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `personId` INTEGER NOT NULL,
                        `personName` TEXT NOT NULL,
                        `templateId` TEXT NOT NULL,
                        `templateLabelBn` TEXT NOT NULL,
                        `headline` TEXT NOT NULL,
                        `customMessage` TEXT NOT NULL,
                        `mascotMood` TEXT NOT NULL,
                        `bgThemeId` TEXT NOT NULL,
                        `glassStyleId` TEXT NOT NULL,
                        `aspectMode` TEXT NOT NULL,
                        `exportFormat` TEXT NOT NULL,
                        `showPhone` INTEGER NOT NULL,
                        `showNotes` INTEGER NOT NULL,
                        `showDueDate` INTEGER NOT NULL,
                        `snapshotRemainingPoisha` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`personId`) REFERENCES `people`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_debt_card_history_personId` ON `debt_card_history` (`personId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_debt_card_history_createdAt` ON `debt_card_history` (`createdAt`)")
            }
        }

        fun getInstance(context: Context): ParaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ParaDatabase::class.java,
                    "para_finance_db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
