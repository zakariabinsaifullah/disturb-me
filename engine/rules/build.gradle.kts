plugins {
    alias(libs.plugins.disturbme.jvm.library)
}

// Pure Kotlin: which rules apply right now, and what to disturb with and when. No Android, fast tests.
dependencies {
    api(projects.core.model)
    implementation(libs.javax.inject)

    testImplementation(projects.core.testing)
}
