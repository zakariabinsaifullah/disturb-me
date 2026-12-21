plugins {
    alias(libs.plugins.disturbme.android.library)
    alias(libs.plugins.disturbme.hilt)
}

android {
    namespace = "com.devzakaria.disturbme.engine.scheduler"
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.core.common)
    implementation(projects.core.data)
    implementation(projects.engine.prayer)
    implementation(projects.engine.disturb)
    api(projects.engine.rules)

    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    testImplementation(projects.core.testing)
}
