package com.ramakoti.app.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.ramakoti.app.domain.model.Chant
import com.ramakoti.app.domain.repository.CustomChantRepository
import com.ramakoti.app.domain.repository.CustomChantSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test

class CustomChantUseCasesTest {

    @Test
    fun `add persists a trimmed chant with cleaned aliases`() = runTest {
        val repo = FakeCustomChantRepository()
        val useCase = AddCustomChantUseCase(repo)

        val id = useCase("  Sri Krishna ", " sri krishna ", listOf(" shri krishna ", "", "  "))

        assertThat(id).isEqualTo(1L)
        val saved = repo.added.single()
        assertThat(saved.displayName).isEqualTo("Sri Krishna")
        assertThat(saved.primaryPhrase).isEqualTo("sri krishna")
        assertThat(saved.aliases).containsExactly("shri krishna")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `add rejects blank name`() = runTest {
        val useCase = AddCustomChantUseCase(FakeCustomChantRepository())
        useCase("  ", "sri krishna", emptyList())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `add rejects blank phrase`() = runTest {
        val useCase = AddCustomChantUseCase(FakeCustomChantRepository())
        useCase("Sri Krishna", "  ", emptyList())
    }

    @Test
    fun `update writes to repository with trimmed values`() = runTest {
        val repo = FakeCustomChantRepository()
        val useCase = UpdateCustomChantUseCase(repo)

        useCase(42L, "  Krishna ", " sri krishna ", listOf("shri krishna"))

        val updated = repo.updated.single()
        assertThat(updated.id).isEqualTo(42L)
        assertThat(updated.displayName).isEqualTo("Krishna")
        assertThat(updated.primaryPhrase).isEqualTo("sri krishna")
        assertThat(updated.aliases).containsExactly("shri krishna")
    }

    @Test
    fun `delete extracts db id from domain id`() = runTest {
        val repo = FakeCustomChantRepository()
        val useCase = DeleteCustomChantUseCase(repo)

        useCase(
            Chant(
                id = Chant.customIdFor(7L),
                displayName = "Custom",
                primaryPhrase = "custom",
                aliases = emptyList(),
                isCustom = true
            )
        )

        assertThat(repo.deleted).containsExactly(7L)
    }

    @Test
    fun `delete ignores built-in chants`() = runTest {
        val repo = FakeCustomChantRepository()
        val useCase = DeleteCustomChantUseCase(repo)

        useCase(
            Chant(
                id = "sri_rama",
                displayNameRes = 0,
                primaryPhrase = "sri rama",
                aliases = emptyList(),
                isCustom = false
            )
        )
        assertThat(repo.deleted).isEmpty()
    }

    @Test
    fun `observe all combines built-in with custom (built-in first)`() = runTest {
        val repo = FakeCustomChantRepository()
        val useCase = ObserveAllChantsUseCase(repo)

        repo.emit(
            listOf(
                Chant(
                    id = Chant.customIdFor(1L),
                    displayName = "Krishna",
                    primaryPhrase = "sri krishna",
                    isCustom = true
                )
            )
        )

        val list = useCase().first()
        // Built-in chants come first
        assertThat(list.first().id).isEqualTo(com.ramakoti.app.domain.model.Chants.ID_SRI_RAMA)
        // Custom is appended at the end
        assertThat(list.last().displayName).isEqualTo("Krishna")
        assertThat(list.last().isCustom).isTrue()
    }
}

// ---- Fakes -----------------------------------------------------------

private class FakeCustomChantRepository : CustomChantRepository {
    data class Saved(
        val displayName: String,
        val primaryPhrase: String,
        val aliases: List<String>
    )

    data class Updated(
        val id: Long,
        val displayName: String,
        val primaryPhrase: String,
        val aliases: List<String>
    )

    val added = mutableListOf<Saved>()
    val updated = mutableListOf<Updated>()
    val deleted = mutableListOf<Long>()
    private val state = MutableStateFlow<List<Chant>>(emptyList())

    fun emit(chants: List<Chant>) { state.value = chants }

    override fun observeAll(): Flow<List<Chant>> = state.asStateFlow()

    override suspend fun add(
        displayName: String,
        primaryPhrase: String,
        aliases: List<String>
    ): Long {
        added += Saved(displayName, primaryPhrase, aliases)
        return added.size.toLong()
    }

    override suspend fun update(
        id: Long,
        displayName: String,
        primaryPhrase: String,
        aliases: List<String>
    ) {
        updated += Updated(id, displayName, primaryPhrase, aliases)
    }

    override suspend fun delete(id: Long) {
        deleted += id
    }

    override suspend fun deleteAll() { state.value = emptyList() }

    override suspend fun findByDomainId(domainId: String): Chant? =
        state.value.firstOrNull { it.id == domainId }

    override suspend fun snapshot(): List<CustomChantSnapshot> = emptyList()

    override suspend fun replaceAll(records: List<CustomChantSnapshot>) {
        // Not exercised by these tests.
    }
}

