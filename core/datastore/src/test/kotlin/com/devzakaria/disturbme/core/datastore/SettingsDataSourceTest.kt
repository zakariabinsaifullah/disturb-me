package com.devzakaria.disturbme.core.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.devzakaria.disturbme.core.model.AppLanguage
import com.devzakaria.disturbme.core.model.CalculationMethod
import com.devzakaria.disturbme.core.model.Goal
import com.devzakaria.disturbme.core.model.PrayerLocation
import com.devzakaria.disturbme.core.model.UserSettings
import com.devzakaria.disturbme.core.model.Waqt
import com.google.common.truth.Truth.assertThat
import java.io.File
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingsDataSourceTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun TestScope.source(file: File = File(tmp.root, "settings.preferences_pb")) =
        SettingsDataSource(PreferenceDataStoreFactory.create(scope = backgroundScope) { file })

    @Test
    fun emptyFileGivesDefaults() = runTest(UnconfinedTestDispatcher()) {
        assertThat(source().settings.first()).isEqualTo(UserSettings())
    }

    @Test
    fun everythingRoundTrips() = runTest(UnconfinedTestDispatcher()) {
        val source = source()
        val pause = Instant.parse("2026-12-20T12:00:00Z")
        source.update {
            it.copy(
                language = AppLanguage.BANGLA,
                use24HourClock = true,
                prayer = it.prayer.copy(
                    method = CalculationMethod.MUSLIM_WORLD_LEAGUE,
                    location = PrayerLocation(23.81, 90.41, "Dhaka", "BD"),
                    adjustments = mapOf(Waqt.FAJR to 2, Waqt.ASR to -1),
                ),
                goals = setOf(Goal.PRAYER, Goal.FOCUS),
                onboardingDone = true,
                pauseAllUntil = pause,
            )
        }
        val s = source.settings.first()
        assertThat(s.language).isEqualTo(AppLanguage.BANGLA)
        assertThat(s.prayer.location?.name).isEqualTo("Dhaka")
        assertThat(s.prayer.adjustments).containsExactly(Waqt.FAJR, 2, Waqt.ASR, -1)
        assertThat(s.pauseAllUntil).isEqualTo(pause)
        assertThat(s.goals).containsExactly(Goal.PRAYER, Goal.FOCUS)

        source.update { it.copy(pauseAllUntil = null, prayer = it.prayer.copy(location = null)) }
        assertThat(source.settings.first().pauseAllUntil).isNull()
        assertThat(source.settings.first().prayer.location).isNull()
    }

    @Test
    fun badAdjustmentTextIsIgnored() {
        assertThat(decodeAdjustments("FAJR:2,NOPE:3,ASR:x,ISHA")).containsExactly(Waqt.FAJR, 2)
        assertThat(encodeAdjustments(mapOf(Waqt.ISHA to 0, Waqt.FAJR to -3))).isEqualTo("FAJR:-3")
    }
}
