plugins {
    alias(libs.plugins.disturbme.android.library)
    alias(libs.plugins.disturbme.hilt)
}

android {
    namespace = "com.devzakaria.disturbme.core.database"
}

dependencies {
    implementation(projects.core.model)
    // Room is added in Phase 2 (P2.3).
}
