package com.devzakaria.disturbme.feature.settings.reliability

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.devzakaria.disturbme.core.common.device.DeviceBrand
import com.devzakaria.disturbme.core.common.permission.PermissionChecker
import com.devzakaria.disturbme.core.data.repository.RuleRepository
import com.devzakaria.disturbme.core.data.repository.ScheduleRepository
import com.devzakaria.disturbme.core.data.repository.SettingsRepository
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
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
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
    /** No prayer place yet, so prayer reminders can't be scheduled. */
    val needsLocation: Boolean = false,
    /** Android 14+: covers can open over the lock screen (full-screen intent permission). */
    val fullScreenAllowed: Boolean = true,
)

/** The slow parts of the check (permissions, Android's alarms): read on open, every 15 s and after "Check now". */
private data class Snapshot(
    val missingPermissions: Int = 0,
    val alarmsMissing: Int = 0,
    val canBeExact: Boolean = true,
    val needsLocation: Boolean = false,
    val fullScreenAllowed: Boolean = true,
    val brand: DeviceBrand = DeviceBrand.OTHER,
)

/** P9.5: one screen that says whether reminders will arrive, and what to fix if not. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ReliabilityViewModel @Inject constructor(
    private val rules: RuleRepository,
    private val schedule: ScheduleRepository,
    private val settings: SettingsRepository,
    @param:ApplicationContext private val context: Context,
    private val checker: PermissionChecker,
    private val alarms: AlarmSetter,
    private val sync: ScheduleSync,
    private val store: ReliabilityStore,
    private val testAlarm: TestAlarm,
    private val clock: DmClock,
) : ViewModel() {
    private val healed = MutableStateFlow<Int?>(null)
    private val refreshes = MutableStateFlow(0)

    /** Only the clock ticks every second (for the test countdown); nothing heavy runs per tick. */
    private val ticker = flow {
        while (true) {
            store.refresh()
            emit(clock.now())
            delay(TICK_MS)
        }
    }

    private val snapshot = refreshes.flatMapLatest {
        flow {
            while (true) {
                emit(readSnapshot())
                delay(SNAPSHOT_MS)
            }
        }
    }.flowOn(Dispatchers.IO)

    val state: StateFlow<ReliabilityUiState> = combine(
        rules.observeRules(),
        schedule.observeAll(),
        combine(store.record, healed) { rel, fixed -> rel to fixed },
        ticker,
        snapshot,
    ) { all, record, (rel, fixed), now, snap ->
        ReliabilityUiState(
            loading = false,
            now = now,
            missingPermissions = snap.missingPermissions,
            alarmsSet = record.count { it.disturb.at.isAfter(now) },
            alarmsMissing = snap.alarmsMissing,
            canBeExact = snap.canBeExact,
            needsMonitor = all.any { it.enabled && it.trigger is Trigger.AppLimit },
            monitorRunning = MonitorStatus.running,
            record = rel,
            brand = snap.brand,
            healed = fixed,
            needsLocation = snap.needsLocation,
            fullScreenAllowed = snap.fullScreenAllowed,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), ReliabilityUiState())

    /** Runs the watchdog's repair now and says how many alarms it restored. */
    fun checkNow() {
        viewModelScope.launch {
            healed.value = sync.heal()
            refresh()
        }
    }

    /** Re-reads permissions and alarms (after returning from a system settings screen). */
    fun refresh() = refreshes.update { it + 1 }

    private suspend fun readSnapshot(): Snapshot {
        val all = rules.getEnabledRules()
        val usesPrayer = all.any { it.trigger is Trigger.Prayer }
        return Snapshot(
            missingPermissions = PermissionRequirements.missingForRules(all, checker.granted()).size,
            alarmsMissing = AlarmAudit.missing(schedule.all(), clock.now(), alarms::isSet).size,
            canBeExact = alarms.canBeExact(),
            needsLocation = usesPrayer && settings.current().prayer.location == null,
            fullScreenAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
                context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent(),
            brand = DeviceBrand.detect(),
        )
    }

    fun startTest() = testAlarm.start()

    private companion object {
        const val TICK_MS = 1_000L
        const val SNAPSHOT_MS = 15_000L
        const val STOP_MS = 5_000L
    }
}
