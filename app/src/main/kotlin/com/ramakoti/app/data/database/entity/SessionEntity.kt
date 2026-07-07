package com.ramakoti.app.data.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ramakoti.app.domain.model.ChantSession

/**
 * Room representation of a completed [ChantSession].
 *
 * Two indexes speed up the two hot queries: history listing by date, and
 * per-chant daily aggregation.
 */
@Entity(
    tableName = "sessions",
    indices = [
        Index(value = ["date"]),
        Index(value = ["chant_id", "date"])
    ]
)
data class SessionEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "chant_id") val chantId: String,
    @ColumnInfo(name = "date") val date: String,
    @ColumnInfo(name = "start_time_ms") val startTimeMs: Long,
    @ColumnInfo(name = "end_time_ms") val endTimeMs: Long,
    @ColumnInfo(name = "duration_ms") val durationMs: Long,
    @ColumnInfo(name = "count") val count: Int,
    @ColumnInfo(name = "created_at_ms") val createdAtMs: Long,
    @ColumnInfo(name = "updated_at_ms") val updatedAtMs: Long
) {
    fun toDomain(): ChantSession = ChantSession(
        id = id,
        chantId = chantId,
        date = date,
        startTimeMs = startTimeMs,
        endTimeMs = endTimeMs,
        durationMs = durationMs,
        count = count,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )

    companion object {
        fun fromDomain(session: ChantSession): SessionEntity = SessionEntity(
            id = session.id,
            chantId = session.chantId,
            date = session.date,
            startTimeMs = session.startTimeMs,
            endTimeMs = session.endTimeMs,
            durationMs = session.durationMs,
            count = session.count,
            createdAtMs = session.createdAtMs,
            updatedAtMs = session.updatedAtMs
        )
    }
}
