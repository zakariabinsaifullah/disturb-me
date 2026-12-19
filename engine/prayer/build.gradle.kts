plugins {
    alias(libs.plugins.disturbme.android.library)
    alias(libs.plugins.disturbme.hilt)
}

android {
    namespace = "com.devzakaria.disturbme.engine.prayer"
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.common)
}
