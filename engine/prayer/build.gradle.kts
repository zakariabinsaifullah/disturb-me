plugins {
    alias(libs.plugins.disturbme.android.library)
    alias(libs.plugins.disturbme.hilt)
    // For reading the reference fixtures in tests.
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.devzakaria.disturbme.engine.prayer"
}

dependencies {
    api(projects.core.model)
    implementation(projects.core.common)
    api(projects.core.data)
    api(projects.core.i18n)
    // Offline prayer time calculation (batoulapps, MIT).
    implementation(libs.adhan)

    testImplementation(projects.core.testing)
    testImplementation(libs.kotlinx.serialization.json)
}
