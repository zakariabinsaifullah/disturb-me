plugins {
    alias(libs.plugins.disturbme.android.feature)
}

android {
    namespace = "com.devzakaria.disturbme.feature.rules"
}

dependencies {
    implementation(projects.core.data)
    implementation(projects.core.common)
    implementation(projects.engine.rules)
    implementation(projects.engine.disturb)
}
