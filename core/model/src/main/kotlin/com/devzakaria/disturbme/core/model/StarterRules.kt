package com.devzakaria.disturbme.core.model

/** The first rules onboarding offers, one per goal. Names come from the UI so they are in the user's language. */
object StarterRules {
    private const val PRAYER_COVER_MINUTES = 10
    private const val SOCIAL_CONTINUOUS_MINUTES = 30
    private const val SOCIAL_DAILY_MINUTES = 60
    private const val FOCUS_START_MINUTE = 20 * 60
    private const val FOCUS_END_MINUTE = 22 * 60

    /** Five prayers: a notification 10 min before, a 10-minute Cover screen at the time, then a check-in. */
    fun prayer(name: String) = Rule(
        name = name,
        trigger = Trigger.Prayer(jumuah = true),
        steps = listOf(
            DisturbStep(DisturbType.NOTIFICATION, offsetMinutes = -10),
            DisturbStep(DisturbType.COVER_SCREEN),
        ),
        strictness = Strictness.NORMAL,
        cover = CoverScreenConfig(durationMinutes = PRAYER_COVER_MINUTES, endAction = CoverEndAction.CHECK_IN),
    )

    /**
     * One shared limit for social and video apps (switching apps doesn't reset it). Uses the installed presets;
     * if none are found, the most common ones so the rule still works once they are installed.
     */
    fun lessSocial(name: String, installedPackages: List<String>) = Rule(
        name = name,
        trigger = Trigger.AppLimit(
            packages = installedPackages.ifEmpty { DEFAULT_SOCIAL },
            continuousLimitMinutes = SOCIAL_CONTINUOUS_MINUTES,
            dailyLimitMinutes = SOCIAL_DAILY_MINUTES,
        ),
        steps = listOf(
            DisturbStep(DisturbType.NOTIFICATION, offsetMinutes = -5),
            DisturbStep(DisturbType.COVER_SCREEN),
        ),
        strictness = Strictness.EASY,
        cover = CoverScreenConfig(message = CoverMessage.BuiltIn("limit_break"), look = CoverLook.DARK),
    )

    /** Evening study block, Saturday to Thursday, covering social and video apps. */
    fun focus(name: String, installedPackages: List<String>) = Rule(
        name = name,
        trigger = Trigger.Schedule(
            window = ActiveHours(FOCUS_START_MINUTE, FOCUS_END_MINUTE),
            blockedPackages = installedPackages.ifEmpty { DEFAULT_SOCIAL },
        ),
        steps = listOf(DisturbStep(DisturbType.COVER_SCREEN)),
        strictness = Strictness.NORMAL,
        cover = CoverScreenConfig(message = CoverMessage.BuiltIn("focus_time"), look = CoverLook.DARK),
        activeDays = ActiveDays.SAT_TO_THU,
    )

    /** Social and video presets, the candidates for limits and focus blocks. */
    val socialCandidates: List<String> =
        AppPresets.all.filter { it.category != AppCategory.MESSAGING }.map { it.packageName }

    private val DEFAULT_SOCIAL = listOf("com.facebook.katana", "com.google.android.youtube", "com.zhiliaoapp.musically")
}
