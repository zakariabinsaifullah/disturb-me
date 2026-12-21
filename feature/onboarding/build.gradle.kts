plugins {
    alias(libs.plugins.disturbme.android.feature)
}

android {
    namespace = "com.devzakaria.disturbme.feature.onboarding"
}

dependencies {
    implementation(projects.core.data)
    implementation(projects.core.common)

    testImplementation(projects.core.testing)
}
