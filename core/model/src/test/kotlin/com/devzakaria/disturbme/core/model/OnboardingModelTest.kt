package com.devzakaria.disturbme.core.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class OnboardingModelTest {
    @Test
    fun prayerOnlyUsersSkipUsageAccess() {
        assertThat(PermissionRequirements.forGoals(setOf(Goal.PRAYER))).containsExactly(
            AppPermission.NOTIFICATIONS,
            AppPermission.EXACT_ALARMS,
            AppPermission.OVERLAY,
            AppPermission.BATTERY,
        ).inOrder()
    }

    @Test
    fun socialUsersSkipExactAlarms() {
        assertThat(PermissionRequirements.forGoals(setOf(Goal.LESS_SOCIAL))).doesNotContain(AppPermission.EXACT_ALARMS)
        assertThat(PermissionRequirements.forGoals(setOf(Goal.LESS_SOCIAL))).contains(AppPermission.USAGE_ACCESS)
    }

    @Test
    fun allGoalsNeedEverything() {
        assertThat(
            PermissionRequirements.forGoals(Goal.entries.toSet()),
        ).containsExactlyElementsIn(AppPermission.entries)
    }

    @Test
    fun rulesNeedWhatTheyUse() {
        val prayerNotifyOnly = Rule(
            name = "P",
            trigger = Trigger.Prayer(),
            steps = listOf(DisturbStep(DisturbType.NOTIFICATION)),
        )
        assertThat(PermissionRequirements.forRules(listOf(prayerNotifyOnly)))
            .containsExactly(AppPermission.NOTIFICATIONS, AppPermission.EXACT_ALARMS)
        val limit = Rule(
            name = "FB",
            trigger = Trigger.AppLimit(listOf("com.facebook.katana"), dailyLimitMinutes = 60),
            steps = listOf(DisturbStep(DisturbType.COVER_SCREEN)),
        )
        assertThat(
            PermissionRequirements.missingForRules(
                listOf(limit, prayerNotifyOnly.copy(enabled = false)),
                setOf(AppPermission.NOTIFICATIONS),
            ),
        )
            .containsExactly(AppPermission.USAGE_ACCESS, AppPermission.OVERLAY).inOrder()
    }

    @Test
    fun defaultsByCountry() {
        assertThat(PrayerDefaults.method("BD")).isEqualTo(CalculationMethod.KARACHI)
        assertThat(PrayerDefaults.madhab("bd")).isEqualTo(Madhab.HANAFI)
        assertThat(PrayerDefaults.method("US")).isEqualTo(CalculationMethod.NORTH_AMERICA)
        assertThat(PrayerDefaults.method("SA")).isEqualTo(CalculationMethod.UMM_AL_QURA)
        assertThat(PrayerDefaults.madhab("SA")).isEqualTo(Madhab.SHAFI)
        assertThat(PrayerDefaults.method("FR")).isEqualTo(CalculationMethod.MUSLIM_WORLD_LEAGUE)
    }

    @Test
    fun nearestCityAndSearch() {
        val index = CityIndex(
            listOf(
                City("dhaka", "Dhaka", "ঢাকা", "BD", 23.8103, 90.4125, PlaceKind.DISTRICT),
                City("savar", "Savar", "সাভার", "BD", 23.8583, 90.2667, PlaceKind.UPAZILA, "Dhaka", "ঢাকা"),
                City("ctg", "Chattogram", "চট্টগ্রাম", "BD", 22.3569, 91.7832, PlaceKind.DISTRICT),
                City("sylhet", "Sylhet", "সিলেট", "BD", 24.8949, 91.8687, PlaceKind.DISTRICT),
                City(
                    "mirsharai", "Mirsharai", "মীরসরাই", "BD", 22.77, 91.57, PlaceKind.UPAZILA,
                    "Chattogram", "চট্টগ্রাম",
                ),
            ),
        )
        val (city, km) = index.nearest(23.75, 90.39) // Dhanmondi
        assertThat(city.id).isEqualTo("dhaka")
        assertThat(km).isLessThan(10.0)
        assertThat(Cities.distanceKm(23.8103, 90.4125, 22.3569, 91.7832)).isWithin(15.0).of(214.0)
        assertThat(index.search("chat").map { it.id }).containsExactly("ctg")
        assertThat(index.search("সিলেট").map { it.id }).containsExactly("sylhet")
        // Prefix matches first; districts before upazilas.
        assertThat(index.search("s").map { it.id }).containsExactly("sylhet", "savar", "mirsharai").inOrder()
        assertThat(index.search("").map { it.id }).doesNotContain("savar")
    }
}

class StarterRulesTest {
    @Test
    fun socialRuleUsesInstalledAppsOrFallsBack() {
        val installed = StarterRules.lessSocial("Social", listOf("com.instagram.android"))
        assertThat((installed.trigger as Trigger.AppLimit).packages).containsExactly("com.instagram.android")
        val fallback = StarterRules.lessSocial("Social", emptyList())
        assertThat((fallback.trigger as Trigger.AppLimit).packages).contains("com.facebook.katana")
    }

    @Test
    fun prayerRuleChecksInAtTheEnd() {
        val rule = StarterRules.prayer("Salah")
        assertThat(rule.cover.endAction).isEqualTo(CoverEndAction.CHECK_IN)
        assertThat(rule.steps.first().offsetMinutes).isEqualTo(-10)
    }

    @Test
    fun messagingIsNotLimitedByDefault() {
        assertThat(StarterRules.socialCandidates).doesNotContain("com.facebook.orca")
    }
}

class PrayerStreaksTest {
    private val today = java.time.LocalDate.of(2026, 12, 20)
    private val at = java.time.Instant.EPOCH

    private fun day(daysAgo: Long, status: PrayerStatus, skip: Waqt? = null) =
        Waqt.entries.filter { it != skip }.map { PrayerCheckIn(today.minusDays(daysAgo), it, status, at) }

    @Test
    fun incompleteTodayDoesNotBreakTheStreak() {
        val log = day(0, PrayerStatus.ON_TIME, skip = Waqt.ISHA) +
            day(1, PrayerStatus.ON_TIME) +
            day(2, PrayerStatus.ON_TIME)
        assertThat(PrayerStreaks.onTime(log, today)).isEqualTo(2)
    }

    @Test
    fun completeTodayCounts() {
        val log = day(0, PrayerStatus.ON_TIME) + day(1, PrayerStatus.ON_TIME)
        assertThat(PrayerStreaks.onTime(log, today)).isEqualTo(2)
    }

    @Test
    fun lateBreaksOnTimeButNotPrayed() {
        val log = day(1, PrayerStatus.ON_TIME) + day(2, PrayerStatus.LATE) + day(3, PrayerStatus.ON_TIME)
        assertThat(PrayerStreaks.onTime(log, today)).isEqualTo(1)
        assertThat(PrayerStreaks.prayed(log, today)).isEqualTo(3)
    }

    @Test
    fun aGapEndsTheStreak() {
        val log = day(1, PrayerStatus.ON_TIME) + day(3, PrayerStatus.ON_TIME)
        assertThat(PrayerStreaks.onTime(log, today)).isEqualTo(1)
        assertThat(PrayerStreaks.onTime(emptyList(), today)).isEqualTo(0)
    }
}
