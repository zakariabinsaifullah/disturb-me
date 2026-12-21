plugins {
    alias(libs.plugins.disturbme.android.library)
    alias(libs.plugins.disturbme.hilt)
}

android {
    namespace = "com.devzakaria.disturbme.engine.monitor"
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.common)
    implementation(projects.core.data)
    implementation(projects.engine.rules)
    implementation(projects.engine.disturb)
    implementation(libs.androidx.core.ktx)

    testImplementation(projects.core.testing)
}
