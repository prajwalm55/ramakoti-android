package com.ramakoti.app.domain.repository

import com.ramakoti.app.domain.model.Chant
import kotlinx.coroutines.flow.Flow

/**
 * Persistence layer for user-defined chants.
 *
 * All read APIs return cold [Flow]s so the picker and settings surfaces update
 * live when a chant is added, edited, or removed.
 */
interface CustomChantRepository {
    fun observeAll(): Flow<List<Chant>>

    suspend fun add(displayName: String, primaryPhrase: String, aliases: List<String>): Long
    suspend fun update(id: Long, displayName: String, primaryPhrase: String, aliases: List<String>)
    suspend fun delete(id: Long)
    suspend fun deleteAll()
    suspend fun findByDomainId(domainId: String): Chant?

    /** Full snapshot used by backup/restore — preserves stable database IDs. */
    suspend fun snapshot(): List<CustomChantSnapshot>

    /** Wipes existing custom chants and re-inserts [records] verbatim (IDs preserved). */
    suspend fun replaceAll(records: List<CustomChantSnapshot>)
}

/**
 * Data-only representation of a custom chant used across the app / backup
 * boundary. Uses the storage-layer id to keep session foreign keys valid
 * across a backup/restore roundtrip.
 */
data class CustomChantSnapshot(
    val id: Long,
    val displayName: String,
    val primaryPhrase: String,
    val aliases: List<String>,
    val createdAtMs: Long
)
