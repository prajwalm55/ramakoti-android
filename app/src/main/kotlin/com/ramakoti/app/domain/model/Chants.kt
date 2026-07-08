package com.ramakoti.app.domain.model

import com.ramakoti.app.R

/**
 * Catalog of built-in chants supported by Ramakoti out of the box.
 *
 * Custom chants live in the database (see
 * `com.ramakoti.app.domain.repository.CustomChantRepository`) and are merged
 * with this list at the domain layer via `ObserveAllChantsUseCase`.
 */
object Chants {
    const val ID_SRI_RAMA = "sri_rama"
    const val ID_JAI_SRI_RAM = "jai_sri_ram"
    const val ID_OM_NAMAH_SHIVAYA = "om_namah_shivaya"
    const val ID_OM_NAMO_NARAYANAYA = "om_namo_narayanaya"
    const val ID_HARE_RAMA_HARE_KRISHNA = "hare_rama_hare_krishna"

    val DEFAULT = Chant(
        id = ID_SRI_RAMA,
        displayNameRes = R.string.chant_sri_rama,
        primaryPhrase = "sri rama",
        aliases = listOf(
            "shri rama", "sriram", "shriram", "sri raam", "sriramaa", "shri raam",
            "sri ram", "shri ram", "shree rama", "shree ram"
        )
    )

    val BUILT_IN: List<Chant> = listOf(
        DEFAULT,
        Chant(
            id = ID_JAI_SRI_RAM,
            displayNameRes = R.string.chant_jai_sri_ram,
            primaryPhrase = "jai sri ram",
            aliases = listOf(
                "jai shri ram", "jai sriram", "jai shriram", "jai sri rama",
                "jay sri ram", "jaya sri ram", "jai shree ram", "jay shree ram"
            )
        ),
        Chant(
            id = ID_OM_NAMAH_SHIVAYA,
            displayNameRes = R.string.chant_om_namah_shivaya,
            primaryPhrase = "om namah shivaya",
            aliases = listOf(
                "om namah shivay", "aum namah shivaya", "om nama shivaya",
                "ohm namah shivaya", "om namah sivaya", "om nama shivay",
                "om namah shivya", "aum nama shivaya"
            )
        ),
        Chant(
            id = ID_OM_NAMO_NARAYANAYA,
            displayNameRes = R.string.chant_om_namo_narayanaya,
            primaryPhrase = "om namo narayanaya",
            aliases = listOf(
                "om namo narayana", "aum namo narayanaya", "om namo narayan",
                "ohm namo narayanaya", "om namo naaraayanaaya"
            )
        ),
        Chant(
            id = ID_HARE_RAMA_HARE_KRISHNA,
            displayNameRes = R.string.chant_hare_rama_hare_krishna,
            primaryPhrase = "hare rama hare krishna",
            aliases = listOf(
                "hare krishna hare rama", "hari rama hari krishna",
                "hare ram hare krishna", "hare krishna hare ram",
                "hare raama hare krishna"
            )
        )
    )

    /** Retained for backwards-compatibility with earlier call-sites. */
    @Deprecated("Use BUILT_IN, or observe combined catalog via ObserveAllChantsUseCase.")
    val ALL: List<Chant> get() = BUILT_IN

    fun builtInById(id: String?): Chant? = BUILT_IN.firstOrNull { it.id == id }

    fun byId(id: String?): Chant = builtInById(id) ?: DEFAULT
}
