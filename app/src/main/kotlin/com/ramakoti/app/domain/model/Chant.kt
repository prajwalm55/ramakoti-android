package com.ramakoti.app.domain.model

/**
 * A chant the user can count.
 *
 * Chants come from two sources:
 *
 *  * **Built-in** chants ship with the app. They have a stable string id
 *    (like `"sri_rama"`) and a localised name via [displayNameRes].
 *  * **Custom** chants are user-defined. Their id has the form
 *    `"custom_<db-row-id>"` and their name is stored raw in [displayName].
 *
 * The UI resolves the visible name through [displayNameRes] first, falling
 * back to [displayName] for custom chants (see `resolvedDisplayName`).
 */
data class Chant(
    val id: String,
    val displayNameRes: Int? = null,
    val displayName: String? = null,
    val primaryPhrase: String,
    val aliases: List<String> = emptyList(),
    val isCustom: Boolean = false
) {
    /** Every phrase (primary + aliases) that should be treated as a hit. */
    val allPhrases: List<String>
        get() = buildList {
            add(primaryPhrase)
            addAll(aliases)
        }

    companion object {
        const val CUSTOM_ID_PREFIX = "custom_"

        fun customIdFor(dbId: Long): String = "$CUSTOM_ID_PREFIX$dbId"
    }
}
