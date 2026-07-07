package com.ramakoti.app.domain.model

/**
 * A predefined chant the user can count.
 *
 * @property id stable identifier persisted in preferences and sessions.
 * @property displayNameRes localised display name string resource id.
 * @property primaryPhrase canonical phrase used to match speech results.
 * @property aliases alternate spellings / pronunciations that also count.
 */
data class Chant(
    val id: String,
    val displayNameRes: Int,
    val primaryPhrase: String,
    val aliases: List<String>
) {
    /** Every phrase (primary + aliases) that should be treated as a hit. */
    val allPhrases: List<String>
        get() = buildList {
            add(primaryPhrase)
            addAll(aliases)
        }
}
