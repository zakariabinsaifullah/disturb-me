plugins {
    alias(libs.plugins.disturbme.android.feature)
}

android {
    namespace = "com.devzakaria.disturbme.feature.prayer"
}

dependencies {
    implementation(projects.core.data)
    implementation(projects.engine.prayer)

    testImplementation(projects.core.testing)
}
