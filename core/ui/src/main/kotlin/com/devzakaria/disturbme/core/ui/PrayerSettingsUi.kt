package com.devzakaria.disturbme.core.ui

import androidx.annotation.StringRes
import com.devzakaria.disturbme.core.model.CalculationMethod
import com.devzakaria.disturbme.core.model.Madhab

@get:StringRes
val CalculationMethod.labelRes: Int
    get() = when (this) {
        CalculationMethod.KARACHI -> R.string.method_karachi
        CalculationMethod.MUSLIM_WORLD_LEAGUE -> R.string.method_mwl
        CalculationMethod.NORTH_AMERICA -> R.string.method_north_america
        CalculationMethod.UMM_AL_QURA -> R.string.method_umm_al_qura
        CalculationMethod.EGYPTIAN -> R.string.method_egyptian
        CalculationMethod.DUBAI -> R.string.method_dubai
        CalculationMethod.QATAR -> R.string.method_qatar
        CalculationMethod.KUWAIT -> R.string.method_kuwait
        CalculationMethod.SINGAPORE -> R.string.method_singapore
        CalculationMethod.TURKEY -> R.string.method_turkey
        CalculationMethod.MOON_SIGHTING_COMMITTEE -> R.string.method_moonsighting
    }

@get:StringRes
val Madhab.labelRes: Int
    get() = when (this) {
        Madhab.HANAFI -> R.string.madhab_hanafi
        Madhab.SHAFI -> R.string.madhab_shafi
    }
