package com.ramakoti.app.data.speech

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Regression + behavioural test-suite for [ChantNormalizer].
 *
 * Covers:
 *  * Strict word-boundary matching (default when `fuzzyWordRatio == null`).
 *  * Lenient fuzzy matching for elderly users (`fuzzyWordRatio == 0.5`),
 *    including Levenshtein-based word similarity and 2-word phrase safety.
 */
class ChantNormalizerTest {

    private val sriRamaPhrases = listOf("sri rama", "shri rama", "sriram")
    private val jaiSriRam = listOf("jai sri ram", "jai shri ram")
    private val omNamahShivaya = listOf("om namah shivaya")

    // ================================================================
    // STRICT MODE (fuzzyWordRatio = null)
    // ================================================================

    @Test
    fun `strict - single occurrence counts as one`() {
        assertThat(ChantNormalizer.countOccurrences("Sri Rama", sriRamaPhrases)).isEqualTo(1)
    }

    @Test
    fun `strict - empty text returns zero`() {
        assertThat(ChantNormalizer.countOccurrences("", sriRamaPhrases)).isEqualTo(0)
        assertThat(ChantNormalizer.countOccurrences("   ", sriRamaPhrases)).isEqualTo(0)
    }

    @Test
    fun `strict - empty phrases returns zero`() {
        assertThat(ChantNormalizer.countOccurrences("Sri Rama", emptyList())).isEqualTo(0)
    }

    @Test
    fun `strict - four consecutive Sri Rama chants count as four (regression)`() {
        val n = ChantNormalizer.countOccurrences(
            "Sri Rama Sri Rama Sri Rama Sri Rama",
            sriRamaPhrases
        )
        assertThat(n).isEqualTo(4)
    }

    @Test
    fun `strict - ten consecutive Sri Rama chants count as ten`() {
        val text = List(10) { "Sri Rama" }.joinToString(separator = " ")
        assertThat(ChantNormalizer.countOccurrences(text, sriRamaPhrases)).isEqualTo(10)
    }

    @Test
    fun `strict - word boundary prevents match inside a longer word`() {
        assertThat(
            ChantNormalizer.countOccurrences("sriramachandra", listOf("sri rama"))
        ).isEqualTo(0)
    }

    @Test
    fun `strict - does not match a partial-word substring`() {
        val n = ChantNormalizer.countOccurrences("sriramacharya sriram", sriRamaPhrases)
        assertThat(n).isEqualTo(1)
    }

    @Test
    fun `strict - overlapping aliases prefer the longest match`() {
        val phrases = listOf("sri rama", "jai sri rama")
        assertThat(
            ChantNormalizer.countOccurrences("jai sri rama", phrases)
        ).isEqualTo(1)
    }

    @Test
    fun `strict - jai sri ram counted independently from sri rama`() {
        val phrases = sriRamaPhrases + jaiSriRam
        assertThat(
            ChantNormalizer.countOccurrences("Jai Sri Ram Sri Rama", phrases)
        ).isEqualTo(2)
    }

    @Test
    fun `strict - long chant Om Namah Shivaya counts every occurrence`() {
        val text = "Om Namah Shivaya Om Namah Shivaya om namah shivaya"
        assertThat(ChantNormalizer.countOccurrences(text, omNamahShivaya)).isEqualTo(3)
    }

    @Test
    fun `strict - heavy punctuation does not break counting`() {
        val n = ChantNormalizer.countOccurrences(
            "!!! Sri Rama... Sri Rama; Sri Rama??? Sri Rama.",
            sriRamaPhrases
        )
        assertThat(n).isEqualTo(4)
    }

    // ================================================================
    // FUZZY MODE (fuzzyWordRatio = 0.5, per user request)
    // ================================================================

    private val fuzzyRatio: Double = 0.5

    @Test
    fun `fuzzy - identical text still counts correctly`() {
        val n = ChantNormalizer.countOccurrences(
            "Sri Rama Sri Rama Sri Rama Sri Rama",
            sriRamaPhrases,
            fuzzyWordRatio = fuzzyRatio
        )
        assertThat(n).isEqualTo(4)
    }

    @Test
    fun `fuzzy - vowel elongation matches`() {
        val n = ChantNormalizer.countOccurrences(
            "sri raama sri raama",
            listOf("sri rama"),
            fuzzyWordRatio = fuzzyRatio
        )
        assertThat(n).isEqualTo(2)
    }

    @Test
    fun `fuzzy - missing h in namah is tolerated`() {
        val n = ChantNormalizer.countOccurrences(
            "om nama shivaya om nama shivaya",
            listOf("om namah shivaya"),
            fuzzyWordRatio = fuzzyRatio
        )
        assertThat(n).isEqualTo(2)
    }

    @Test
    fun `fuzzy - shivay short form for shivaya is tolerated`() {
        val n = ChantNormalizer.countOccurrences(
            "om namah shivay",
            listOf("om namah shivaya"),
            fuzzyWordRatio = fuzzyRatio
        )
        assertThat(n).isEqualTo(1)
    }

    @Test
    fun `fuzzy - three word phrase counts when middle word is fuzzy`() {
        // "om name shivaya" — user swaps "namah" → "name" (Levenshtein 1).
        val n = ChantNormalizer.countOccurrences(
            "om name shivaya",
            listOf("om namah shivaya"),
            fuzzyWordRatio = fuzzyRatio
        )
        assertThat(n).isEqualTo(1)
    }

    @Test
    fun `fuzzy - two word phrase requires first word to match`() {
        // For a 2-word phrase, only having the second word match should NOT
        // count — this prevents a lone "rama" (a very common word) from being
        // falsely attributed to "sri rama".
        val n = ChantNormalizer.countOccurrences(
            "hello rama",
            listOf("sri rama"),
            fuzzyWordRatio = fuzzyRatio
        )
        assertThat(n).isEqualTo(0)
    }

    @Test
    fun `fuzzy - two word phrase with first word match counts`() {
        // "sri" is the first word; second word may vary a little.
        val n = ChantNormalizer.countOccurrences(
            "sri hello",
            listOf("sri rama"),
            fuzzyWordRatio = fuzzyRatio
        )
        assertThat(n).isEqualTo(1)
    }

    @Test
    fun `fuzzy - four rapid chants with mispronunciation`() {
        val n = ChantNormalizer.countOccurrences(
            "sri raam sri rama shri rama sri raama",
            listOf("sri rama"),
            fuzzyWordRatio = fuzzyRatio
        )
        assertThat(n).isEqualTo(4)
    }

    @Test
    fun `fuzzy - unrelated text does not count`() {
        val n = ChantNormalizer.countOccurrences(
            "the weather is nice today",
            sriRamaPhrases,
            fuzzyWordRatio = fuzzyRatio
        )
        assertThat(n).isEqualTo(0)
    }

    @Test
    fun `fuzzy - single-word phrase requires exact fuzzy match`() {
        // "om" (single word) — random text should not count.
        val n = ChantNormalizer.countOccurrences(
            "hello world today",
            listOf("om"),
            fuzzyWordRatio = fuzzyRatio
        )
        assertThat(n).isEqualTo(0)
    }

    @Test
    fun `fuzzy - single-word phrase counts multiple occurrences`() {
        val n = ChantNormalizer.countOccurrences(
            "om om om",
            listOf("om"),
            fuzzyWordRatio = fuzzyRatio
        )
        assertThat(n).isEqualTo(3)
    }

    @Test
    fun `fuzzy - three word phrase requires 2 of 3 word matches`() {
        // Only 1 of 3 words matches — below the 50 % threshold.
        val n = ChantNormalizer.countOccurrences(
            "om word word",
            listOf("om namah shivaya"),
            fuzzyWordRatio = fuzzyRatio
        )
        assertThat(n).isEqualTo(0)
    }

    // ================================================================
    // Word similarity helpers
    // ================================================================

    @Test
    fun `wordSimilar - identical words are similar`() {
        assertThat(ChantNormalizer.isFuzzyWordMatch("sri", "sri")).isTrue()
    }

    @Test
    fun `wordSimilar - one edit within threshold is similar`() {
        // "rama" vs "raama" (insert one 'a') — Levenshtein 1, threshold 2 for 5-char words.
        assertThat(ChantNormalizer.isFuzzyWordMatch("rama", "raama")).isTrue()
    }

    @Test
    fun `wordSimilar - unrelated words are not similar`() {
        assertThat(ChantNormalizer.isFuzzyWordMatch("hello", "world")).isFalse()
    }

    @Test
    fun `wordSimilar - very short words require exact match`() {
        // 2-char words can't be fuzzy-matched (avoids matching "ok" to "on").
        assertThat(ChantNormalizer.isFuzzyWordMatch("om", "on")).isFalse()
        assertThat(ChantNormalizer.isFuzzyWordMatch("om", "om")).isTrue()
    }

    @Test
    fun `levenshtein - basic distances`() {
        assertThat(ChantNormalizer.levenshtein("kitten", "sitting")).isEqualTo(3)
        assertThat(ChantNormalizer.levenshtein("rama", "raama")).isEqualTo(1)
        assertThat(ChantNormalizer.levenshtein("abc", "abc")).isEqualTo(0)
        assertThat(ChantNormalizer.levenshtein("", "abc")).isEqualTo(3)
        assertThat(ChantNormalizer.levenshtein("abc", "")).isEqualTo(3)
    }

    // ================================================================
    // Simulated speech recognition streams
    // ================================================================

    @Test
    fun `simulated Android hypothesis stream ends at correct count (strict)`() {
        val stream = listOf(
            "sri",
            "sri rama",
            "sri rama sri",
            "sri rama sri rama",
            "sri rama sri rama sri rama",
            "sri rama sri rama sri rama sri rama"
        )
        var lastCount = 0
        val counts = stream.map { text ->
            val h = ChantNormalizer.countOccurrences(text, sriRamaPhrases)
            check(h >= lastCount) { "Count regressed: was $lastCount, now $h for '$text'" }
            lastCount = h
            h
        }
        assertThat(counts).containsExactly(0, 1, 1, 2, 3, 4).inOrder()
    }

    @Test
    fun `simulated Android hypothesis stream ends at correct count (fuzzy)`() {
        val stream = listOf(
            "shri",
            "shri rama",
            "shri raama shri",
            "shri raama shri rama",
            "shri raama shri rama sri raam",
            "shri raama shri rama sri raam sri rama"
        )
        var lastCount = 0
        for (text in stream) {
            val h = ChantNormalizer.countOccurrences(
                haystack = text,
                phrases = sriRamaPhrases,
                fuzzyWordRatio = fuzzyRatio
            )
            check(h >= lastCount) { "Fuzzy count regressed: was $lastCount, now $h for '$text'" }
            lastCount = h
        }
        assertThat(lastCount).isEqualTo(4)
    }
}
