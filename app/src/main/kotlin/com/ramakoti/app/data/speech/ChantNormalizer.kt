package com.ramakoti.app.data.speech

import java.util.Locale

/**
 * Utilities for turning raw speech text into count-comparable form.
 *
 * The normaliser:
 *  * lowercases (locale-invariant),
 *  * strips punctuation,
 *  * collapses whitespace,
 *  * and enforces word-boundary matching so "sri rama" doesn't match inside
 *    "srirama123" or "prasrirama".
 *
 * ### Counting algorithm
 * Each candidate phrase is padded with a single **leading** space (not both
 * ends). The haystack is also padded with a single leading space. A match at
 * position `i` is only accepted if the character immediately after the match
 * (`i + phrase.length`) is either the end of string, a space, or would be a
 * word boundary after normalisation. On a successful match we advance
 * `index` to `i + phrase.length` (the space that follows), so the same
 * boundary space naturally becomes the leading space of the *next* candidate
 * match. This is the key correctness detail — the previous implementation
 * consumed both boundaries and therefore skipped every other occurrence,
 * counting only 2 of 4 chants for "Sri Rama Sri Rama Sri Rama Sri Rama".
 */
object ChantNormalizer {

    private val punctuationRegex = Regex("[^\\p{L}\\p{Nd}\\s]")
    private val whitespaceRegex = Regex("\\s+")

    /** Return the pure normalised form of [text] (no leading / trailing padding). */
    fun normalize(text: String): String =
        text.lowercase(Locale.ROOT)
            .replace(punctuationRegex, " ")
            .replace(whitespaceRegex, " ")
            .trim()

    /** [normalize] but with a single leading space for boundary safety. */
    private fun withLeadingSpace(text: String): String {
        val n = normalize(text)
        return if (n.isEmpty()) "" else " $n"
    }

    /**
     * Count how many non-overlapping occurrences of any [phrases] appear in
     * [haystack].
     *
     * * Case, punctuation, and extra whitespace are all ignored.
     * * Phrases are matched greedily **longest-first** so an alias like
     *   `"jai sri rama"` wins over its substring `"sri rama"`, preventing
     *   double counts.
     * * A match is only accepted when the character following the match is
     *   a space or the end of the haystack — so `"srirama"` inside `"prasriramanand"`
     *   is *not* counted, but `"sri rama sri rama"` correctly yields 2.
     */
    fun countOccurrences(haystack: String, phrases: List<String>): Int {
        if (phrases.isEmpty()) return 0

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
            // Only attempt to match at a boundary — the character at `index`
            // must be a space (which is the leading-space of a candidate phrase).
            if (haystackPadded[index] != ' ') {
                index++
                continue
            }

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
                // Advance PAST the letters, landing on (or just before) the
                // trailing boundary space so it can serve as the leading space
                // of the next candidate phrase.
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
}
