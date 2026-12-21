package com.devzakaria.disturbme.privacy

import android.Manifest
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * P9.11: usage data never leaves the phone because the app cannot reach the internet at all. This reads the
 * final merged manifest (every library's permissions included), so a new dependency that adds INTERNET fails
 * the build instead of slipping into a release.
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class NoNetworkTest {
    private val requested: List<String> by lazy {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions.orEmpty().toList()
    }

    @Test
    fun appCannotUseTheInternet() {
        assertThat(requested).isNotEmpty()
        assertThat(requested).doesNotContain(Manifest.permission.INTERNET)
    }

    @Test
    fun noAdvertisingId() {
        assertThat(requested).doesNotContain("com.google.android.gms.permission.AD_ID")
    }

    @Test
    fun backupIsOffSoNothingLeavesThePhone() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val flags = context.packageManager.getApplicationInfo(context.packageName, 0).flags
        assertThat(flags and android.content.pm.ApplicationInfo.FLAG_ALLOW_BACKUP).isEqualTo(0)
    }

    /** P11.6: v1.0 limits apps with Usage access only; an Accessibility service would need its own Play review. */
    @Test
    fun noAccessibilityService() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val services = context.packageManager
            .getPackageInfo(context.packageName, PackageManager.GET_SERVICES).services.orEmpty()
        assertThat(services).isNotEmpty() // the cover and monitor services are there, so the list is real
        assertThat(services.map { it.permission }).doesNotContain(Manifest.permission.BIND_ACCESSIBILITY_SERVICE)
    }
}
