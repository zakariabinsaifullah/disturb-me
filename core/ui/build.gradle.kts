plugins {
    alias(libs.plugins.disturbme.android.compose)
}

android {
    namespace = "com.devzakaria.disturbme.core.ui"
}

dependencies {
    api(projects.core.designsystem)
    implementation(projects.core.model)
}
