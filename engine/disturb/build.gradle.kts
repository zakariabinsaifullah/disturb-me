plugins {
    // Compose: the Cover screen and Alarm screen are drawn by this module (Phase 5).
    alias(libs.plugins.disturbme.android.compose)
    alias(libs.plugins.disturbme.hilt)
}

android {
    namespace = "com.devzakaria.disturbme.engine.disturb"
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.common)
    implementation(projects.core.ui)
    implementation(projects.core.data)
    implementation(projects.engine.prayer)
    implementation(projects.engine.rules)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    testImplementation(projects.core.testing)
}
