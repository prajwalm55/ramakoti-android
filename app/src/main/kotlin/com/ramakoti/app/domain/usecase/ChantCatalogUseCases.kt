package com.ramakoti.app.domain.usecase

import com.ramakoti.app.domain.model.Chant
import com.ramakoti.app.domain.model.Chants
import com.ramakoti.app.domain.repository.CustomChantRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Emits the merged list of built-in + user-defined chants. Built-in chants
 * always come first so the picker shows the classic order at the top and the
 * user's custom chants below.
 */
class ObserveAllChantsUseCase @Inject constructor(
    private val customChantRepository: CustomChantRepository
) {
    operator fun invoke(): Flow<List<Chant>> =
        customChantRepository.observeAll().map { custom ->
            Chants.BUILT_IN + custom
        }
}

class AddCustomChantUseCase @Inject constructor(
    private val customChantRepository: CustomChantRepository
) {
    suspend operator fun invoke(
        displayName: String,
        primaryPhrase: String,
        aliases: List<String>
    ): Long {
        require(displayName.isNotBlank()) { "Chant name cannot be empty." }
        require(primaryPhrase.isNotBlank()) { "Chant phrase cannot be empty." }
        return customChantRepository.add(
            displayName = displayName.trim(),
            primaryPhrase = primaryPhrase.trim(),
            aliases = aliases.map { it.trim() }.filter { it.isNotBlank() }
        )
    }
}

class UpdateCustomChantUseCase @Inject constructor(
    private val customChantRepository: CustomChantRepository
) {
    suspend operator fun invoke(
        id: Long,
        displayName: String,
        primaryPhrase: String,
        aliases: List<String>
    ) {
        require(displayName.isNotBlank()) { "Chant name cannot be empty." }
        require(primaryPhrase.isNotBlank()) { "Chant phrase cannot be empty." }
        customChantRepository.update(
            id = id,
            displayName = displayName.trim(),
            primaryPhrase = primaryPhrase.trim(),
            aliases = aliases.map { it.trim() }.filter { it.isNotBlank() }
        )
    }
}

class DeleteCustomChantUseCase @Inject constructor(
    private val customChantRepository: CustomChantRepository
) {
    suspend operator fun invoke(chant: Chant) {
        if (!chant.isCustom) return
        val dbId = chant.id.removePrefix(Chant.CUSTOM_ID_PREFIX).toLongOrNull() ?: return
        customChantRepository.delete(dbId)
    }
}

class ResolveChantByIdUseCase @Inject constructor(
    private val customChantRepository: CustomChantRepository
) {
    suspend operator fun invoke(id: String?): Chant {
        Chants.builtInById(id)?.let { return it }
        if (id != null) {
            customChantRepository.findByDomainId(id)?.let { return it }
        }
        return Chants.DEFAULT
    }
}
