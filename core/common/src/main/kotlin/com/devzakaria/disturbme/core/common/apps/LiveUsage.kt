package com.devzakaria.disturbme.core.common.apps

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Today's app time as the monitor counts it, second by second (the usage log only gets a session when it ends).
 * Empty when the monitor isn't running.
 */
@Singleton
class LiveUsage @Inject constructor() {
    private val _today = MutableStateFlow<Map<String, Long>>(emptyMap())
    val today: StateFlow<Map<String, Long>> = _today.asStateFlow()

    fun publish(millisByPackage: Map<String, Long>) {
        _today.value = millisByPackage
    }
}
