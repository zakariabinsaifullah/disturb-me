plugins {
    alias(libs.plugins.disturbme.android.library)
    alias(libs.plugins.disturbme.hilt)
}

android {
    namespace = "com.devzakaria.disturbme.engine.strictness"
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.common)
}
