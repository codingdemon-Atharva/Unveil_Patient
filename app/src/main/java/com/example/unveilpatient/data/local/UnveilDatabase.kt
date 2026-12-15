package com.example.unveilpatient.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.unveilpatient.data.security.DatabaseKeyManager
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(
    entities = [
        PatientEntity::class,
        JournalEntryEntity::class,
        HealthRecordEntity::class,
        HealthIssueEntity::class,
        ConsentBlackBoxEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class UnveilDatabase : RoomDatabase() {

    abstract fun patientDao(): PatientDao

    abstract fun journalEntryDao(): JournalEntryDao

    abstract fun healthRecordDao(): HealthRecordDao

    abstract fun healthIssueDao(): HealthIssueDao

    abstract fun consentBlackBoxDao(): ConsentBlackBoxDao

    companion object {

        @Volatile
        private var INSTANCE: UnveilDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS journal_entries (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        description TEXT NOT NULL,
                        category TEXT NOT NULL,
                        mood TEXT,
                        intensity INTEGER,
                        entryDate INTEGER NOT NULL,
                        includeInAiAnalysis INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS health_records (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        category TEXT NOT NULL,
                        recordDate INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        documentUri TEXT,
                        documentName TEXT,
                        documentMimeType TEXT,
                        includeInAiAnalysis INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS health_issues (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        description TEXT NOT NULL,
                        bodySystem TEXT NOT NULL,
                        discomfortType TEXT NOT NULL,
                        bodyLocation TEXT NOT NULL,
                        startDate INTEGER NOT NULL,
                        frequency TEXT NOT NULL,
                        intensity INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        improvingFactors TEXT NOT NULL,
                        worseningFactors TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS consent_black_box (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        timestampMillis INTEGER NOT NULL,
                        sessionId TEXT NOT NULL,
                        doctorIdHash TEXT NOT NULL,
                        maskingLevel INTEGER NOT NULL,
                        recordCount INTEGER NOT NULL,
                        trustMatchCode TEXT NOT NULL,
                        eventType TEXT NOT NULL,
                        prevChainHash TEXT NOT NULL,
                        entryHash TEXT NOT NULL,
                        crc16 INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): UnveilDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also {
                    INSTANCE = it
                }
            }
        }

        private fun buildDatabase(context: Context): UnveilDatabase {
            System.loadLibrary("sqlcipher")

            val passphrase = DatabaseKeyManager.getOrCreatePassphrase(context)
            val factory = SupportOpenHelperFactory(passphrase)

            return Room.databaseBuilder(
                context,
                UnveilDatabase::class.java,
                "unveil_patient.db"
            )
                .openHelperFactory(factory)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                .build()
        }
    }
}
