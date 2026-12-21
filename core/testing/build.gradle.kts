plugins {
    alias(libs.plugins.disturbme.jvm.library)
}

// Test helpers shared by every module's tests (fake clock, sample rules). Never a main dependency.
dependencies {
    api(projects.core.model)
    api(libs.kotlinx.coroutines.test)
}
