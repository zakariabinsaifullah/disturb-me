plugins {
    // Compose: the Cover screen and Alarm screen are drawn by this module.
    alias(libs.plugins.disturbme.android.compose)
    alias(libs.plugins.disturbme.hilt)
}

android {
    namespace = "com.devzakaria.disturbme.engine.disturb"
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.common)
    implementation(projects.core.ui)
}
