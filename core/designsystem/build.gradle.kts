plugins {
    alias(libs.plugins.disturbme.android.compose)
}

android {
    namespace = "com.devzakaria.disturbme.core.designsystem"
}

dependencies {
    // Exposed so every UI module gets Material 3 and the icon set through the design system.
    api(libs.androidx.compose.material3)
    api(libs.androidx.compose.material.icons.extended)
    api(projects.core.i18n)
}
