package com.ramakoti.app.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.ramakoti.app.data.database.dao.GoalDao
import com.ramakoti.app.data.database.dao.SessionDao
import com.ramakoti.app.data.database.entity.GoalEntity
import com.ramakoti.app.data.database.entity.SessionEntity

/**
 * The single Room database for Ramakoti.
 *
 * Version 1 is the initial schema. New migrations should be appended when the
 * schema evolves — Room's exported JSON schemas (see `app/schemas/`) are the
 * authoritative record and are checked-in for reproducible builds.
 */
@Database(
    entities = [
        SessionEntity::class,
        GoalEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class RamakotiDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao
    abstract fun goalDao(): GoalDao

    companion object {
        const val DATABASE_NAME = "ramakoti.db"
    }
}
