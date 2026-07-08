package com.ramakoti.app.data.repository

import com.ramakoti.app.core.util.DateProvider
import com.ramakoti.app.data.database.dao.CustomChantDao
import com.ramakoti.app.data.database.entity.CustomChantEntity
import com.ramakoti.app.domain.model.Chant
import com.ramakoti.app.domain.repository.CustomChantRepository
import com.ramakoti.app.domain.repository.CustomChantSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CustomChantRepositoryImpl @Inject constructor(
    private val dao: CustomChantDao,
    private val dateProvider: DateProvider
) : CustomChantRepository {

    override fun observeAll(): Flow<List<Chant>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun add(
        displayName: String,
        primaryPhrase: String,
        aliases: List<String>
    ): Long {
        val entity = CustomChantEntity(
            id = 0,
            displayName = displayName.trim(),
            primaryPhrase = primaryPhrase.trim(),
            aliases = CustomChantEntity.encodeAliases(aliases),
            createdAtMs = dateProvider.nowMs()
        )
        return dao.insert(entity)
    }

    override suspend fun update(
        id: Long,
        displayName: String,
        primaryPhrase: String,
        aliases: List<String>
    ) {
        val existing = dao.findById(id) ?: return
        val entity = existing.copy(
            displayName = displayName.trim(),
            primaryPhrase = primaryPhrase.trim(),
            aliases = CustomChantEntity.encodeAliases(aliases)
        )
        dao.update(entity)
    }

    override suspend fun delete(id: Long) {
        val existing = dao.findById(id) ?: return
        dao.delete(existing)
    }

    override suspend fun deleteAll() {
        dao.deleteAll()
    }

    override suspend fun findByDomainId(domainId: String): Chant? {
        if (!domainId.startsWith(Chant.CUSTOM_ID_PREFIX)) return null
        val dbId = domainId.removePrefix(Chant.CUSTOM_ID_PREFIX).toLongOrNull() ?: return null
        return dao.findById(dbId)?.toDomain()
    }

    override suspend fun snapshot(): List<CustomChantSnapshot> =
        dao.observeAll().first().map { entity ->
            CustomChantSnapshot(
                id = entity.id,
                displayName = entity.displayName,
                primaryPhrase = entity.primaryPhrase,
                aliases = CustomChantEntity.decodeAliases(entity.aliases),
                createdAtMs = entity.createdAtMs
            )
        }

    override suspend fun replaceAll(records: List<CustomChantSnapshot>) {
        dao.deleteAll()
        records.forEach { record ->
            dao.insert(
                CustomChantEntity(
                    id = record.id,
                    displayName = record.displayName,
                    primaryPhrase = record.primaryPhrase,
                    aliases = CustomChantEntity.encodeAliases(record.aliases),
                    createdAtMs = record.createdAtMs
                )
            )
        }
    }
}
