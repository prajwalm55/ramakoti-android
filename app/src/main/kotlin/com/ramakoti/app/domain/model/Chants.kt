package com.ramakoti.app.domain.model

import com.ramakoti.app.R

/**
 * Catalog of chants supported by Ramakoti.
 *
 * Aliases capture common spelling and pronunciation variations that the
 * Android [android.speech.SpeechRecognizer] may emit for the same chant.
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
        aliases = listOf("shri rama", "sriram", "shriram", "sri raam", "sriramaa", "shri raam")
    )

    val ALL: List<Chant> = listOf(
        DEFAULT,
        Chant(
            id = ID_JAI_SRI_RAM,
            displayNameRes = R.string.chant_jai_sri_ram,
            primaryPhrase = "jai sri ram",
            aliases = listOf(
                "jai shri ram", "jai sriram", "jai shriram", "jai sri rama", "jay sri ram", "jaya sri ram"
            )
        ),
        Chant(
            id = ID_OM_NAMAH_SHIVAYA,
            displayNameRes = R.string.chant_om_namah_shivaya,
            primaryPhrase = "om namah shivaya",
            aliases = listOf(
                "om namah shivay", "aum namah shivaya", "om nama shivaya", "ohm namah shivaya",
                "om namah sivaya", "om nama shivay"
            )
        ),
        Chant(
            id = ID_OM_NAMO_NARAYANAYA,
            displayNameRes = R.string.chant_om_namo_narayanaya,
            primaryPhrase = "om namo narayanaya",
            aliases = listOf(
                "om namo narayana", "aum namo narayanaya", "om namo narayan", "ohm namo narayanaya"
            )
        ),
        Chant(
            id = ID_HARE_RAMA_HARE_KRISHNA,
            displayNameRes = R.string.chant_hare_rama_hare_krishna,
            primaryPhrase = "hare rama hare krishna",
            aliases = listOf(
                "hare krishna hare rama", "hari rama hari krishna", "hare ram hare krishna",
                "hare krishna hare ram"
            )
        )
    )

    fun byId(id: String?): Chant = ALL.firstOrNull { it.id == id } ?: DEFAULT
}
