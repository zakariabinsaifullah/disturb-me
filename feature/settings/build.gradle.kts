plugins {
    alias(libs.plugins.disturbme.android.feature)
}

android {
    namespace = "com.devzakaria.disturbme.feature.settings"
}

dependencies {
    implementation(projects.core.data)
    implementation(projects.core.common)
    implementation(projects.engine.scheduler)
    implementation(projects.engine.monitor)
}
