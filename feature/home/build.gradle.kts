plugins {
    alias(libs.plugins.disturbme.android.feature)
}

android {
    namespace = "com.devzakaria.disturbme.feature.home"
}

dependencies {
    implementation(projects.core.data)
    implementation(projects.core.common)
    implementation(projects.engine.prayer)
    implementation(projects.engine.rules)
    implementation(libs.play.review.ktx)
}
