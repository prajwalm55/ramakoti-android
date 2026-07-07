package com.ramakoti.app.data.speech

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Verifies chant matching behaviour that the whole product hinges on.
 */
class ChantNormalizerTest {

    private val sriRamaPhrases = listOf("sri rama", "shri rama", "sriram")
    private val omNamahShivayaPhrases = listOf("om namah shivaya")

    @Test
    fun `single occurrence counts as one`() {
        val n = ChantNormalizer.countOccurrences("Sri Rama", sriRamaPhrases)
        assertThat(n).isEqualTo(1)
    }

    @Test
    fun `multiple occurrences are counted independently`() {
        val n = ChantNormalizer.countOccurrences(
            "Sri Rama sri rama Sri Rama",
            sriRamaPhrases
        )
        assertThat(n).isEqualTo(3)
    }

    @Test
    fun `punctuation and capitalization are ignored`() {
        val n = ChantNormalizer.countOccurrences(
            "SRI, RAMA! sri-rama...  sri rama.",
            sriRamaPhrases
        )
        assertThat(n).isEqualTo(3)
    }

    @Test
    fun `alias variants are counted`() {
        val n = ChantNormalizer.countOccurrences("shri rama, sriram", sriRamaPhrases)
        assertThat(n).isEqualTo(2)
    }

    @Test
    fun `no false positives from unrelated words`() {
        val n = ChantNormalizer.countOccurrences("Hello world", sriRamaPhrases)
        assertThat(n).isEqualTo(0)
    }

    @Test
    fun `long chant matches without confusion`() {
        val n = ChantNormalizer.countOccurrences(
            "Om Namah Shivaya Om Namah Shivaya om namah shivaya",
            omNamahShivayaPhrases
        )
        assertThat(n).isEqualTo(3)
    }

    @Test
    fun `empty text returns zero`() {
        assertThat(ChantNormalizer.countOccurrences("", sriRamaPhrases)).isEqualTo(0)
        assertThat(ChantNormalizer.countOccurrences("   ", sriRamaPhrases)).isEqualTo(0)
    }

    @Test
    fun `empty phrases returns zero`() {
        assertThat(ChantNormalizer.countOccurrences("Sri Rama", emptyList())).isEqualTo(0)
    }

    @Test
    fun `overlapping aliases do not double count`() {
        // "sri rama" is a substring of "jai sri rama". With longest-first ordering,
        // the alias "jai sri rama" wins and consumes the substring.
        val phrases = listOf("sri rama", "jai sri rama")
        val n = ChantNormalizer.countOccurrences("jai sri rama", phrases)
        assertThat(n).isEqualTo(1)
    }
}
