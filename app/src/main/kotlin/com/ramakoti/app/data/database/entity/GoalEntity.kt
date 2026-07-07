package com.ramakoti.app.data.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ramakoti.app.domain.model.Goal

@Entity(
    tableName = "goals",
    indices = [Index(value = ["chant_id"])]
)
data class GoalEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "target") val target: Int,
    @ColumnInfo(name = "chant_id") val chantId: String?,
    @ColumnInfo(name = "created_at_ms") val createdAtMs: Long,
    @ColumnInfo(name = "completed_at_ms") val completedAtMs: Long?
) {
    fun toDomain() = Goal(
        id = id,
        target = target,
        chantId = chantId,
        createdAtMs = createdAtMs,
        completedAtMs = completedAtMs
    )

    companion object {
        fun fromDomain(g: Goal) = GoalEntity(
            id = g.id,
            target = g.target,
            chantId = g.chantId,
            createdAtMs = g.createdAtMs,
            completedAtMs = g.completedAtMs
        )
    }
}
