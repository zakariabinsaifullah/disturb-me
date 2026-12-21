package com.devzakaria.disturbme.core.model

/** Everything the app may ask the user to allow, in the order onboarding asks for them. */
enum class AppPermission {
    /** Runtime prompt on Android 13+. Needed for every reminder. */
    NOTIFICATIONS,

    /** User grant on Android 12+ / 14+. Prayer reminders at the exact minute. */
    EXACT_ALARMS,

    /** Settings toggle. Knowing which app is open and for how long. */
    USAGE_ACCESS,

    /** Settings toggle. Drawing the Cover screen over other apps. */
    OVERLAY,

    /** Battery optimisation off, so phone makers don't kill reminders. Strongly recommended, not required. */
    BATTERY,
}

object PermissionRequirements {
    /** Permissions needed for [goals]. Notifications and battery are always in the list. */
    fun forGoals(goals: Set<Goal>): List<AppPermission> {
        val needed = buildSet {
            add(AppPermission.NOTIFICATIONS)
            if (Goal.PRAYER in goals) {
                add(AppPermission.EXACT_ALARMS)
                add(AppPermission.OVERLAY)
            }
            if (Goal.LESS_SOCIAL in goals) {
                add(AppPermission.USAGE_ACCESS)
                add(AppPermission.OVERLAY)
            }
            if (Goal.FOCUS in goals) {
                add(AppPermission.EXACT_ALARMS)
                add(AppPermission.USAGE_ACCESS)
                add(AppPermission.OVERLAY)
            }
            add(AppPermission.BATTERY)
        }
        return AppPermission.entries.filter { it in needed }
    }

    /** Permissions the user's enabled rules actually rely on (used by the health check). */
    fun forRules(rules: List<Rule>): Set<AppPermission> =
        rules.filter { it.enabled }.flatMapTo(mutableSetOf()) { rule -> forRule(rule) }

    private fun forRule(rule: Rule): List<AppPermission> = buildList {
        add(AppPermission.NOTIFICATIONS)
        when (val trigger = rule.trigger) {
            is Trigger.Prayer -> add(AppPermission.EXACT_ALARMS)

            is Trigger.AppLimit -> add(AppPermission.USAGE_ACCESS)

            is Trigger.Schedule -> {
                add(AppPermission.EXACT_ALARMS)
                if (trigger.blockedPackages.isNotEmpty()) add(AppPermission.USAGE_ACCESS)
            }
        }
        if (DisturbType.COVER_SCREEN in rule.disturbTypes) add(AppPermission.OVERLAY)
    }

    /** Missing permissions a rule depends on. Battery is advice, not a hard requirement, so it never counts. */
    fun missingForRules(rules: List<Rule>, granted: Set<AppPermission>): List<AppPermission> =
        AppPermission.entries.filter { it in forRules(rules) && it !in granted }
}
