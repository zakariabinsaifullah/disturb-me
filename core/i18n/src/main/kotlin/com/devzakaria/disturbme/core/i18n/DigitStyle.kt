package com.devzakaria.disturbme.core.i18n

/** Which digits to show in times, timers and stats. The user picks this in Settings (P8.18). */
enum class DigitStyle {
    /** 0123456789 */
    LATIN,

    /** ০১২৩৪৫৬৭৮৯ */
    BANGLA,
}

private const val BANGLA_ZERO = '০'

/** Replaces ASCII digits with the chosen style; every other character is kept. */
fun String.withDigits(style: DigitStyle): String = when (style) {
    DigitStyle.LATIN -> this

    DigitStyle.BANGLA -> buildString(length) {
        for (c in this@withDigits) append(if (c in '0'..'9') BANGLA_ZERO + (c - '0') else c)
    }
}

/** Replaces Bangla digits with ASCII digits (for parsing what a user typed). */
fun String.toLatinDigits(): String = buildString(length) {
    for (c in this@toLatinDigits) append(if (c in BANGLA_ZERO..'৯') '0' + (c - BANGLA_ZERO) else c)
}
