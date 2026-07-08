package com.ramakoti.app.data.speech

import java.util.Locale
import kotlin.math.min

/**
 * Utilities for turning raw speech text into count-comparable form.
 *
 * ### Two matching modes
 *
 * **Strict mode ([countOccurrences] with `fuzzyWordRatio == null`)** — Uses a
 * word-boundary aware exact matcher. Fast, precise, zero false positives.
 * Great for people with clear pronunciation.
 *
 * **Lenient mode ([countOccurrences] with a non-null `fuzzyWordRatio`)** —
 * Adds tolerance for the ways elderly devotees actually chant: slurred
 * consonants, doubled vowels ("raama" for "rama"), softened h's ("nama" for
 * "namah"), and missed final syllables ("shivay" for "shivaya"). Concretely:
 *
 *   * Normalise both haystack and phrase (lowercase, strip punctuation,
 *     collapse whitespace).
 *   * Split into word lists.
 *   * Slide a window of `phraseWords.size` words over the recognised text.
 *   * For each window position, count how many phrase words fuzzy-match
 *     (Levenshtein ≤ adaptive threshold) the word at the corresponding
 *     window position, preserving order.
 *   * Accept as a hit when matched-word ratio ≥ [fuzzyWordRatio] **and**
 *     for 2-word phrases the first word must be a match (this prevents
 *     a lone "sri" from counting as a full "Sri Rama").
 *   * On a hit, advance past the window (non-overlapping).
 *
 * Levenshtein distance is O(len(a)·len(b)) but phrase / word lengths are
 * both single digits in practice, so counting a 30-second recognition
 * segment is well below 1 ms even on old hardware.
 */
object ChantNormalizer {

    private val punctuationRegex = Regex("[^\\p{L}\\p{Nd}\\s]")
    private val whitespaceRegex = Regex("\\s+")

    /** Return the pure normalised form of [text] (lowercase, no punctuation). */
    fun normalize(text: String): String =
        text.lowercase(Locale.ROOT)
            .replace(punctuationRegex, " ")
            .replace(whitespaceRegex, " ")
            .trim()

    /**
     * Count non-overlapping occurrences of any of [phrases] in [haystack].
     *
     * @param fuzzyWordRatio when null, only exact word-boundary matches are
     *   accepted; when 0.0 < ratio ≤ 1.0, fuzzy word-based matching is used
     *   with `ratio` as the required minimum matched-word ratio. Ratios
     *   above 1.0 are clamped, and ratios ≤ 0 fall back to exact matching.
     */
    fun countOccurrences(
        haystack: String,
        phrases: List<String>,
        fuzzyWordRatio: Double? = null
    ): Int {
        if (phrases.isEmpty()) return 0
        return if (fuzzyWordRatio == null || fuzzyWordRatio <= 0.0) {
            countExact(haystack, phrases)
        } else {
            countFuzzy(haystack, phrases, fuzzyWordRatio.coerceAtMost(1.0))
        }
    }

    // -------- Exact word-boundary matcher ----------------------------------

    private fun withLeadingSpace(text: String): String {
        val n = normalize(text)
        return if (n.isEmpty()) "" else " $n"
    }

    private fun countExact(haystack: String, phrases: List<String>): Int {
        val haystackPadded = withLeadingSpace(haystack)
        if (haystackPadded.isEmpty()) return 0

        val paddedPhrases: List<String> = phrases
            .asSequence()
            .map { withLeadingSpace(it) }
            .filter { it.isNotEmpty() }
            .distinct()
            .sortedByDescending { it.length }
            .toList()
        if (paddedPhrases.isEmpty()) return 0

        var total = 0
        var index = 0
        val hayLength = haystackPadded.length

        while (index < hayLength) {
            if (haystackPadded[index] != ' ') { index++; continue }

            var matchedLength = 0
            for (phrase in paddedPhrases) {
                if (phrase.length > hayLength - index) continue
                if (!regionMatches(haystackPadded, index, phrase)) continue
                val afterEnd = index + phrase.length
                val boundaryOk = afterEnd == hayLength || haystackPadded[afterEnd] == ' '
                if (!boundaryOk) continue
                matchedLength = phrase.length
                break
            }

            if (matchedLength > 0) {
                total++
                index += matchedLength
            } else {
                index++
            }
        }
        return total
    }

    private fun regionMatches(source: CharSequence, start: Int, target: CharSequence): Boolean {
        if (start + target.length > source.length) return false
        for (i in target.indices) {
            if (source[start + i] != target[i]) return false
        }
        return true
    }

    // -------- Fuzzy word-window matcher ------------------------------------

    private fun countFuzzy(haystack: String, phrases: List<String>, ratio: Double): Int {
        val hayWords: List<String> = normalize(haystack)
            .split(' ')
            .filter { it.isNotEmpty() }
        if (hayWords.isEmpty()) return 0

        val phraseWordLists: List<List<String>> = phrases
            .asSequence()
            .map { normalize(it).split(' ').filter { w -> w.isNotEmpty() } }
            .filter { it.isNotEmpty() }
            .distinctBy { it.joinToString(" ") }
            .sortedByDescending { it.size }
            .toList()
        if (phraseWordLists.isEmpty()) return 0

        var count = 0
        var i = 0
        while (i < hayWords.size) {
            var matched = false
            var matchLength = 0

            for (phrase in phraseWordLists) {
                val n = phrase.size
                if (i + n > hayWords.size) continue
                val window = hayWords.subList(i, i + n)
                val matches = countAlignedWordMatches(window, phrase)

                val requiredMatches = requiredMatchesFor(n, ratio)
                if (matches < requiredMatches) continue

                // Extra safety for 2-word phrases: the first word must match
                // exactly-or-fuzzily. Prevents "sri anything" from counting.
                if (n == 2 && !isFuzzyWordMatch(window[0], phrase[0])) continue

                matched = true
                matchLength = n
                break
            }

            if (matched) {
                count++
                i += matchLength
            } else {
                i++
            }
        }
        return count
    }

    /** How many words must fuzzy-match for a hit at the given ratio. */
    private fun requiredMatchesFor(phraseSize: Int, ratio: Double): Int = when (phraseSize) {
        1 -> 1
        else -> {
            val floor = kotlin.math.ceil(phraseSize * ratio).toInt()
            floor.coerceAtLeast(1)
        }
    }

    private fun countAlignedWordMatches(window: List<String>, phrase: List<String>): Int {
        var matches = 0
        for (j in phrase.indices) {
            if (isFuzzyWordMatch(window[j], phrase[j])) matches++
        }
        return matches
    }

    /**
     * Two words are considered "close enough" if they are identical, or their
     * Levenshtein distance is within an adaptive threshold based on the
     * longer of the two lengths — 1 edit for very short words, up to 2 for
     * medium words, and 3 for long words. Very short words (≤ 2 chars) must
     * match exactly to avoid pathological false positives.
     */
    internal fun isFuzzyWordMatch(a: String, b: String): Boolean {
        if (a == b) return true
        val maxLen = maxOf(a.length, b.length)
        if (maxLen <= 2) return false
        val threshold = when {
            maxLen <= 4 -> 1
            maxLen <= 7 -> 2
            else -> 3
        }
        return levenshtein(a, b) <= threshold
    }

    /** Classic dynamic-programming Levenshtein distance. */
    internal fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length

        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)

        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            val tmp = prev; prev = curr; curr = tmp
        }
        return prev[b.length]
    }
}
