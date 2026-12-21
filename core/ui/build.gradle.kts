plugins {
    alias(libs.plugins.disturbme.android.compose)
}

android {
    namespace = "com.devzakaria.disturbme.core.ui"
}

dependencies {
    api(projects.core.designsystem)
    api(projects.core.model)
    implementation(libs.androidx.appcompat)
}
