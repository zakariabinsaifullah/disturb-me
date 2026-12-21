plugins {
    alias(libs.plugins.disturbme.android.library)
    alias(libs.plugins.disturbme.hilt)
}

android {
    namespace = "com.devzakaria.disturbme.core.common"
}

dependencies {
    api(libs.kotlinx.coroutines.android)
    api(projects.core.model)
    implementation(libs.androidx.core.ktx)
}
