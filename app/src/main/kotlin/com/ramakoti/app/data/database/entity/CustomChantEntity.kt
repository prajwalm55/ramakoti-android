package com.ramakoti.app.data.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.ramakoti.app.domain.model.Chant

/**
 * Room row for a user-defined chant. Aliases are persisted as a semicolon-
 * separated string (chosen because commas or pipes would collide with common
 * user input in the "primary phrase" field of Sanskrit chants).
 */
@Entity(tableName = "custom_chants")
data class CustomChantEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id") val id: Long = 0,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "primary_phrase") val primaryPhrase: String,
    @ColumnInfo(name = "aliases") val aliases: String,
    @ColumnInfo(name = "created_at_ms") val createdAtMs: Long
) {
    fun toDomain(): Chant = Chant(
        id = Chant.customIdFor(id),
        displayNameRes = null,
        displayName = displayName,
        primaryPhrase = primaryPhrase,
        aliases = decodeAliases(aliases),
        isCustom = true
    )

    companion object {
        private const val ALIAS_DELIMITER = ";"

        fun encodeAliases(aliases: List<String>): String =
            aliases.map { it.trim() }.filter { it.isNotBlank() }.joinToString(ALIAS_DELIMITER)

        fun decodeAliases(raw: String): List<String> =
            if (raw.isBlank()) emptyList()
            else raw.split(ALIAS_DELIMITER).map { it.trim() }.filter { it.isNotBlank() }
    }
}
