package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ChatSessionEntity::class,
        ChatMessageEntity::class,
        TokenUsageEntity::class,
        RoleplayMessageEntity::class,
    ],
    version = 5,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun tokenUsageDao(): TokenUsageDao
    abstract fun roleplayDao(): RoleplayDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `token_usage` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `model` TEXT NOT NULL,
                        `promptTokens` INTEGER NOT NULL,
                        `completionTokens` INTEGER NOT NULL,
                        `totalTokens` INTEGER NOT NULL,
                        `isEstimated` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_token_usage_timestamp` ON `token_usage` (`timestamp`)",
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `token_usage_v3` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `ts_millis` INTEGER NOT NULL,
                        `model` TEXT NOT NULL,
                        `prompt_tokens` INTEGER NOT NULL,
                        `completion_tokens` INTEGER NOT NULL,
                        `total_tokens` INTEGER NOT NULL,
                        `estimasi` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    INSERT INTO `token_usage_v3` (`id`, `ts_millis`, `model`, `prompt_tokens`, `completion_tokens`, `total_tokens`, `estimasi`)
                    SELECT `id`, `timestamp`, `model`, `promptTokens`, `completionTokens`, `totalTokens`, `isEstimated`
                    FROM `token_usage`
                    """.trimIndent(),
                )
                db.execSQL("DROP TABLE `token_usage`")
                db.execSQL("ALTER TABLE `token_usage_v3` RENAME TO `token_usage`")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_token_usage_ts_millis` ON `token_usage` (`ts_millis`)",
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `roleplay_messages` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `modeId` TEXT NOT NULL,
                        `role` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_roleplay_messages_modeId` ON `roleplay_messages` (`modeId`)",
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `token_usage` ADD COLUMN `source` TEXT NOT NULL DEFAULT 'chat'",
                )
                db.execSQL(
                    "ALTER TABLE `token_usage` ADD COLUMN `roleplay_mode` TEXT NOT NULL DEFAULT ''",
                )
            }
        }

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "ai_saya_local.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
