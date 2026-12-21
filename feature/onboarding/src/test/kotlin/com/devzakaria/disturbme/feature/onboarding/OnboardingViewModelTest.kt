package com.devzakaria.disturbme.feature.onboarding

import android.location.Location
import com.devzakaria.disturbme.core.common.apps.InstalledApps
import com.devzakaria.disturbme.core.common.funnel.FunnelLog
import com.devzakaria.disturbme.core.common.location.CoarseLocation
import com.devzakaria.disturbme.core.common.permission.PermissionChecker
import com.devzakaria.disturbme.core.data.repository.CityRepository
import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.data.repository.SettingsRepository
import com.devzakaria.disturbme.core.model.AppLanguage
import com.devzakaria.disturbme.core.model.AppPermission
import com.devzakaria.disturbme.core.model.CalculationMethod
import com.devzakaria.disturbme.core.model.City
import com.devzakaria.disturbme.core.model.CityIndex
import com.devzakaria.disturbme.core.model.Goal
import com.devzakaria.disturbme.core.model.Madhab
import com.devzakaria.disturbme.core.model.PlaceKind
import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.Trigger
import com.devzakaria.disturbme.core.model.UserSettings
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {
    private var saved = UserSettings()
    private val savedRules = mutableListOf<Rule>()
    private val settings = mockk<SettingsRepository> {
        val transform = slot<(UserSettings) -> UserSettings>()
        coEvery { update(capture(transform)) } answers { saved = transform.captured(saved) }
    }
    private val rules = mockk<RuleRepository> {
        coEvery { save(any()) } answers {
            savedRules += firstArg<Rule>()
            1L
        }
    }
    private val permissions =
        mockk<PermissionChecker> { every { granted() } returns setOf(AppPermission.NOTIFICATIONS) }
    private val installed = mockk<InstalledApps> { every { installedOf(any()) } returns listOf("com.facebook.katana") }
    private val location = mockk<CoarseLocation>()
    private val funnel = mockk<FunnelLog>(relaxed = true)
    private val places = CityIndex(
        listOf(
            City("bd-d-dhaka", "Dhaka", "ঢাকা", "BD", 23.8103, 90.4125, PlaceKind.DISTRICT),
            City("w-riyadh", "Riyadh", "রিয়াদ", "SA", 24.7136, 46.6753),
        ),
    )
    private val cityRepo = mockk<CityRepository> { coEvery { index() } returns places }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vm() = OnboardingViewModel(settings, rules, permissions, installed, location, cityRepo, funnel)

    @Test
    fun walksThroughStepsAndBack() {
        val vm = vm()
        vm.next()
        assertThat(vm.state.value.step).isEqualTo(OnboardingStep.GOALS)
        vm.next() // no goal yet: stays
        assertThat(vm.state.value.step).isEqualTo(OnboardingStep.GOALS)
        vm.toggleGoal(Goal.LESS_SOCIAL)
        vm.next()
        assertThat(vm.state.value.step).isEqualTo(OnboardingStep.PERMISSIONS)
        assertThat(vm.back()).isTrue()
        assertThat(vm.back()).isTrue()
        assertThat(vm.back()).isFalse()
    }

    @Test
    fun pickingACityUsesThatCountrysDefaults() {
        val vm = vm()
        vm.pickCity(places.byId("w-riyadh")!!)
        assertThat(vm.state.value.location?.name).isEqualTo("Riyadh")
        assertThat(vm.state.value.method).isEqualTo(CalculationMethod.UMM_AL_QURA)
        assertThat(vm.state.value.madhab).isEqualTo(Madhab.SHAFI)
    }

    @Test
    fun gpsFixNearDhakaIsNamedDhaka() = runTest {
        val fix = mockk<Location> {
            every { latitude } returns 23.75
            every { longitude } returns 90.39
        }
        every { location.hasPermission() } returns true
        coEvery { location.current(any()) } returns fix
        val vm = vm()
        vm.useMyLocation()
        assertThat(vm.state.value.location?.name).isEqualTo("Dhaka")
        assertThat(vm.state.value.locationStatus).isEqualTo(LocationStatus.IDLE)
    }

    @Test
    fun citySearchFillsResults() {
        val vm = vm()
        vm.searchCities("ঢাকা")
        assertThat(vm.state.value.cityResults.map { it.english }).containsExactly("Dhaka")
    }

    @Test
    fun deniedLocationShowsFailure() {
        every { location.hasPermission() } returns false
        val vm = vm()
        vm.useMyLocation()
        assertThat(vm.state.value.locationStatus).isEqualTo(LocationStatus.FAILED)
    }

    @Test
    fun finishSavesChosenRulesAndSettings() = runTest {
        val vm = vm()
        vm.selectLanguage(AppLanguage.BANGLA)
        vm.toggleGoal(Goal.PRAYER)
        vm.toggleGoal(Goal.LESS_SOCIAL)
        vm.toggleStarterRule(Goal.PRAYER) // user unticks the prayer rule
        var done = false
        vm.finish(StarterRuleNames("Salah", "Social", "Study")) { done = true }
        assertThat(done).isTrue()
        assertThat(savedRules.map { it.name }).containsExactly("Social")
        assertThat((savedRules.single().trigger as Trigger.AppLimit).packages).containsExactly("com.facebook.katana")
        assertThat(saved.onboardingDone).isTrue()
        assertThat(saved.goals).containsExactly(Goal.PRAYER, Goal.LESS_SOCIAL)
        assertThat(saved.language).isEqualTo(AppLanguage.BANGLA)
        coVerify(exactly = 1) { rules.save(any()) }
    }
}
