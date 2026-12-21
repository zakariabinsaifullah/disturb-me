package com.devzakaria.disturbme.core.common.apps

import kotlinx.coroutines.flow.StateFlow

/**
 * Which app is on screen right now (package name), as seen by the usage monitor. Null when unknown: the screen
 * is off, usage access is off, or the monitor isn't running. Consumers must treat null as "don't know".
 */
interface ForegroundApps {
    val current: StateFlow<String?>
}
