package com.ramakoti.app.data.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.ramakoti.app.data.database.entity.SessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: SessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sessions: List<SessionEntity>)

    @Update
    suspend fun update(session: SessionEntity)

    @Delete
    suspend fun delete(session: SessionEntity)

    @Query("DELETE FROM sessions")
    suspend fun deleteAll()

    @Query("SELECT * FROM sessions WHERE id = :id")
    suspend fun findById(id: Long): SessionEntity?

    @Query("SELECT * FROM sessions ORDER BY start_time_ms DESC")
    fun observeAll(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions WHERE start_time_ms BETWEEN :fromMs AND :toMs ORDER BY start_time_ms DESC")
    fun observeInRange(fromMs: Long, toMs: Long): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions WHERE date = :date ORDER BY start_time_ms DESC")
    fun observeByDate(date: String): Flow<List<SessionEntity>>

    @Query("SELECT COALESCE(SUM(count), 0) FROM sessions WHERE date = :date")
    fun observeCountForDate(date: String): Flow<Int>

    @Query("SELECT COALESCE(SUM(count), 0) FROM sessions")
    fun observeTotalCount(): Flow<Int>

    @Query(
        "SELECT date AS date, " +
                "SUM(count) AS count, " +
                "COUNT(*) AS sessions, " +
                "SUM(duration_ms) AS durationMs " +
                "FROM sessions " +
                "WHERE start_time_ms BETWEEN :fromMs AND :toMs " +
                "GROUP BY date ORDER BY date ASC"
    )
    fun observeDailyTotals(fromMs: Long, toMs: Long): Flow<List<DailyTotalRow>>

    @Query(
        "SELECT date AS date, " +
                "SUM(count) AS count, " +
                "COUNT(*) AS sessions, " +
                "SUM(duration_ms) AS durationMs " +
                "FROM sessions " +
                "GROUP BY date ORDER BY date ASC"
    )
    fun observeAllDailyTotals(): Flow<List<DailyTotalRow>>

    @Query("SELECT COUNT(*) FROM sessions")
    suspend fun countSessions(): Int
}

/** Projection used by grouped daily aggregate queries. */
data class DailyTotalRow(
    val date: String,
    val count: Int,
    val sessions: Int,
    val durationMs: Long
) {
    companion object {
        /** Guard against `sum(0 rows)` in Room returning `null` even though we alias to a non-null field. */
        fun coerce(date: String, count: Int?, sessions: Int?, durationMs: Long?): DailyTotalRow =
            DailyTotalRow(
                date = date,
                count = count ?: 0,
                sessions = sessions ?: 0,
                durationMs = durationMs ?: 0L
            )
    }
}

