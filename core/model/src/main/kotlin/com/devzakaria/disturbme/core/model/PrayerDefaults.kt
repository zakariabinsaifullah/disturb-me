package com.devzakaria.disturbme.core.model

/**
 * Sensible defaults by country (feature plan: Karachi + Hanafi in Bangladesh, ISNA in North America,
 * Umm al-Qura in Saudi Arabia, Muslim World League elsewhere). The user can always change them.
 */
object PrayerDefaults {
    private val methodByCountry: Map<String, CalculationMethod> = buildMap {
        listOf("BD", "PK", "IN", "AF", "NP", "LK").forEach { put(it, CalculationMethod.KARACHI) }
        listOf("US", "CA").forEach { put(it, CalculationMethod.NORTH_AMERICA) }
        put("SA", CalculationMethod.UMM_AL_QURA)
        listOf("EG", "SD", "LY", "SY", "LB", "JO", "PS", "IQ").forEach { put(it, CalculationMethod.EGYPTIAN) }
        put("AE", CalculationMethod.DUBAI)
        put("QA", CalculationMethod.QATAR)
        put("KW", CalculationMethod.KUWAIT)
        listOf("SG", "MY", "ID", "BN").forEach { put(it, CalculationMethod.SINGAPORE) }
        put("TR", CalculationMethod.TURKEY)
        put("GB", CalculationMethod.MOON_SIGHTING_COMMITTEE)
    }

    /** Countries where most Muslims follow the Hanafi school, so Asr starts later. */
    private val hanafiCountries = setOf("BD", "PK", "IN", "AF", "NP", "LK", "TR", "TJ", "UZ", "KZ", "KG", "TM")

    fun method(countryCode: String): CalculationMethod =
        methodByCountry[countryCode.uppercase()] ?: CalculationMethod.MUSLIM_WORLD_LEAGUE

    fun madhab(countryCode: String): Madhab = if (countryCode.uppercase() in
        hanafiCountries
    ) {
        Madhab.HANAFI
    } else {
        Madhab.SHAFI
    }
}
