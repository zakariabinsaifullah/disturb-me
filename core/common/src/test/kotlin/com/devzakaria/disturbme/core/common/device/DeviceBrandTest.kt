package com.devzakaria.disturbme.core.common.device

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DeviceBrandTest {
    @Test
    fun recognisesBrandsSoldInBangladesh() {
        assertThat(DeviceBrand.detect("Xiaomi", "Redmi")).isEqualTo(DeviceBrand.XIAOMI)
        assertThat(DeviceBrand.detect("Xiaomi", "POCO")).isEqualTo(DeviceBrand.XIAOMI)
        assertThat(DeviceBrand.detect("samsung", "samsung")).isEqualTo(DeviceBrand.SAMSUNG)
        assertThat(DeviceBrand.detect("realme", "realme")).isEqualTo(DeviceBrand.OPPO_REALME)
        assertThat(DeviceBrand.detect("OPPO", "OPPO")).isEqualTo(DeviceBrand.OPPO_REALME)
        assertThat(DeviceBrand.detect("vivo", "iQOO")).isEqualTo(DeviceBrand.VIVO)
        assertThat(DeviceBrand.detect("TECNO MOBILE LIMITED", "TECNO")).isEqualTo(DeviceBrand.TRANSSION)
        assertThat(DeviceBrand.detect("INFINIX MOBILITY LIMITED", "Infinix")).isEqualTo(DeviceBrand.TRANSSION)
        assertThat(DeviceBrand.detect("WALTON", "WALTON")).isEqualTo(DeviceBrand.WALTON_SYMPHONY)
        assertThat(DeviceBrand.detect("Symphony", "Symphony")).isEqualTo(DeviceBrand.WALTON_SYMPHONY)
        assertThat(DeviceBrand.detect("HONOR", "HONOR")).isEqualTo(DeviceBrand.HUAWEI_HONOR)
        assertThat(DeviceBrand.detect("Google", "google")).isEqualTo(DeviceBrand.OTHER)
    }
}
