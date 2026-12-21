plugins {
    alias(libs.plugins.disturbme.android.feature)
}

android {
    namespace = "com.devzakaria.disturbme.feature.insights"
}

dependencies {
    implementation(projects.core.data)
    implementation(projects.core.common)
}
