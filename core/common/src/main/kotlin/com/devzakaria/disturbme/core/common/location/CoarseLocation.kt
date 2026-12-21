package com.devzakaria.disturbme.core.common.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import com.devzakaria.disturbme.core.common.Dispatcher
import com.devzakaria.disturbme.core.common.DmDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.Executors
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * One coarse location fix for prayer times, without Google Play services (works on every phone).
 * Uses a recent last-known fix when there is one, otherwise asks the network provider once.
 */
class CoarseLocation @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:Dispatcher(DmDispatcher.IO) private val io: CoroutineDispatcher,
) {
    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission") // Checked by hasPermission().
    suspend fun current(timeoutMillis: Long = TIMEOUT_MS): Location? = withContext(io) {
        if (!hasPermission()) return@withContext null
        val manager = context.getSystemService(LocationManager::class.java)
        val providers = manager.getProviders(true)
        val recent = providers.mapNotNull { manager.getLastKnownLocation(it) }
            .filter { System.currentTimeMillis() - it.time < MAX_AGE_MS }
            .maxByOrNull { it.time }
        recent ?: withTimeoutOrNull(timeoutMillis) {
            val provider = when {
                LocationManager.NETWORK_PROVIDER in providers -> LocationManager.NETWORK_PROVIDER
                LocationManager.PASSIVE_PROVIDER in providers -> LocationManager.PASSIVE_PROVIDER
                else -> providers.firstOrNull()
            } ?: return@withTimeoutOrNull null
            suspendCancellableCoroutine { cont ->
                val signal = CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                LocationManagerCompat.getCurrentLocation(
                    manager,
                    provider,
                    signal,
                    Executors.newSingleThreadExecutor(),
                ) {
                    cont.resume(it)
                }
            }
        }
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
        const val MAX_AGE_MS = 6 * 60 * 60 * 1000L // prayer times barely change within a few km or hours
    }
}
