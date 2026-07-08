package com.ramakoti.app.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ramakoti.app.data.database.dao.CustomChantDao
import com.ramakoti.app.data.database.dao.GoalDao
import com.ramakoti.app.data.database.dao.SessionDao
import com.ramakoti.app.data.database.entity.CustomChantEntity
import com.ramakoti.app.data.database.entity.GoalEntity
import com.ramakoti.app.data.database.entity.SessionEntity

/**
 * The single Room database for Ramakoti.
 *
 * Version history:
 *  * v1 — initial schema (sessions, goals).
 *  * v2 — introduces `custom_chants` table for user-defined chants. Existing
 *    session and goal data is preserved via [MIGRATION_1_2].
 */
@Database(
    entities = [
        SessionEntity::class,
        GoalEntity::class,
        CustomChantEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class RamakotiDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao
    abstract fun goalDao(): GoalDao
    abstract fun customChantDao(): CustomChantDao

    companion object {
        const val DATABASE_NAME = "ramakoti.db"

        /** v1 → v2: add the `custom_chants` table (idempotent). */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_chants` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `display_name` TEXT NOT NULL,
                        `primary_phrase` TEXT NOT NULL,
                        `aliases` TEXT NOT NULL,
                        `created_at_ms` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }
    }
}
