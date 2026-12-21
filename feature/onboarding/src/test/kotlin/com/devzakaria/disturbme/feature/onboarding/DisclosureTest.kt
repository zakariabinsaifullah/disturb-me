package com.devzakaria.disturbme.feature.onboarding

import com.devzakaria.disturbme.core.model.AppPermission
import com.devzakaria.disturbme.feature.onboarding.permission.PermissionRequester
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** P11.5 (Play policy): usage access and overlay are explained in the app before their system screens open. */
class DisclosureTest {
    private val opened = mutableListOf<AppPermission>()
    private val requester =
        PermissionRequester(requestRuntime = {}, openSettings = { opened += it }, isRuntime = { false })

    @Test
    fun usageAccessWaitsForContinue() {
        requester.request(AppPermission.USAGE_ACCESS)
        assertThat(requester.disclosing).isEqualTo(AppPermission.USAGE_ACCESS)
        assertThat(opened).isEmpty()
        requester.acceptDisclosure()
        assertThat(opened).containsExactly(AppPermission.USAGE_ACCESS)
        assertThat(requester.disclosing).isNull()
    }

    @Test
    fun notNowOpensNothing() {
        requester.request(AppPermission.OVERLAY)
        requester.declineDisclosure()
        assertThat(opened).isEmpty()
        assertThat(requester.disclosing).isNull()
    }

    @Test
    fun otherPermissionsGoStraightToTheirScreen() {
        requester.request(AppPermission.EXACT_ALARMS)
        assertThat(opened).containsExactly(AppPermission.EXACT_ALARMS)
        assertThat(requester.disclosing).isNull()
    }
}
