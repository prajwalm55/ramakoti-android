package com.ramakoti.app.data.database.entity

import com.google.common.truth.Truth.assertThat
import com.ramakoti.app.domain.model.Chant
import org.junit.Test

class CustomChantEntityTest {

    @Test
    fun `encode then decode preserves aliases`() {
        val encoded = CustomChantEntity.encodeAliases(listOf("shri krishna", " sri krishnaa ", ""))
        val decoded = CustomChantEntity.decodeAliases(encoded)
        assertThat(decoded).containsExactly("shri krishna", "sri krishnaa").inOrder()
    }

    @Test
    fun `encode empty list is empty string`() {
        assertThat(CustomChantEntity.encodeAliases(emptyList())).isEmpty()
        assertThat(CustomChantEntity.decodeAliases("")).isEmpty()
    }

    @Test
    fun `toDomain builds a proper custom chant`() {
        val entity = CustomChantEntity(
            id = 5L,
            displayName = "Sri Krishna",
            primaryPhrase = "sri krishna",
            aliases = "shri krishna;sri krishnaa",
            createdAtMs = 1_700_000_000_000L
        )
        val chant = entity.toDomain()

        assertThat(chant.id).isEqualTo(Chant.customIdFor(5L))
        assertThat(chant.displayName).isEqualTo("Sri Krishna")
        assertThat(chant.primaryPhrase).isEqualTo("sri krishna")
        assertThat(chant.aliases).containsExactly("shri krishna", "sri krishnaa").inOrder()
        assertThat(chant.isCustom).isTrue()
        assertThat(chant.displayNameRes).isNull()
    }
}
