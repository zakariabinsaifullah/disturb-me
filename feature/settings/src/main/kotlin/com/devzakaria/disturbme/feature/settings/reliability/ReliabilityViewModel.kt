package com.devzakaria.disturbme.feature.settings.reliability

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devzakaria.disturbme.core.common.device.DeviceBrand
import com.devzakaria.disturbme.core.common.permission.PermissionChecker
import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.data.repository.ScheduleRepository
import com.devzakaria.disturbme.core.model.PermissionRequirements
import com.devzakaria.disturbme.core.model.Trigger
import com.devzakaria.disturbme.core.model.time.DmClock
import com.devzakaria.disturbme.engine.monitor.MonitorStatus
import com.devzakaria.disturbme.engine.scheduler.AlarmAudit
import com.devzakaria.disturbme.engine.scheduler.AlarmSetter
import com.devzakaria.disturbme.engine.scheduler.ReliabilityRecord
import com.devzakaria.disturbme.engine.scheduler.ReliabilityStore
import com.devzakaria.disturbme.engine.scheduler.ScheduleSync
import com.devzakaria.disturbme.engine.scheduler.TestAlarm
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ReliabilityUiState(
    val loading: Boolean = true,
    val now: Instant = Instant.EPOCH,
    val missingPermissions: Int = 0,
    /** Reminders set for the next 48 hours. */
    val alarmsSet: Int = 0,
    /** Of those, how many Android no longer holds (the watchdog or "Check now" sets them again). */
    val alarmsMissing: Int = 0,
    val canBeExact: Boolean = true,
    val needsMonitor: Boolean = false,
    val monitorRunning: Boolean = false,
    val record: ReliabilityRecord = ReliabilityRecord(),
    val brand: DeviceBrand = DeviceBrand.OTHER,
    /** Set right after "Check now": how many alarms it had to restore. */
    val healed: Int? = null,
)

/** P9.5: one screen that says whether reminders will arrive, and what to fix if not. */
@HiltViewModel
class ReliabilityViewModel @Inject constructor(
    rules: RuleRepository,
    private val schedule: ScheduleRepository,
    private val checker: PermissionChecker,
    private val alarms: AlarmSetter,
    private val sync: ScheduleSync,
    private val store: ReliabilityStore,
    private val testAlarm: TestAlarm,
    private val clock: DmClock,
) : ViewModel() {
    private val healed = MutableStateFlow<Int?>(null)
    private val ticker = flow {
        while (true) {
            store.refresh()
            emit(clock.now())
            delay(TICK_MS)
        }
    }

    val state: StateFlow<ReliabilityUiState> = combine(
        rules.observeRules(),
        schedule.observeAll(),
        store.record,
        ticker,
        healed,
    ) { all, record, rel, now, fixed ->
        val future = record.filter { it.disturb.at.isAfter(now) }
        ReliabilityUiState(
            loading = false,
            now = now,
            missingPermissions = PermissionRequirements.missingForRules(all, checker.granted()).size,
            alarmsSet = future.size,
            alarmsMissing = AlarmAudit.missing(record, now, alarms::isSet).size,
            canBeExact = alarms.canBeExact(),
            needsMonitor = all.any { it.enabled && it.trigger is Trigger.AppLimit },
            monitorRunning = MonitorStatus.running,
            record = rel,
            brand = DeviceBrand.detect(),
            healed = fixed,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), ReliabilityUiState())

    /** Runs the watchdog's repair now and says how many alarms it restored. */
    fun checkNow() {
        viewModelScope.launch { healed.value = sync.heal() }
    }

    fun startTest() = testAlarm.start()

    private companion object {
        const val TICK_MS = 1_000L
        const val STOP_MS = 5_000L
    }
}
