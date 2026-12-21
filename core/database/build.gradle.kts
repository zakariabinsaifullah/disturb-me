plugins {
    alias(libs.plugins.disturbme.android.library)
    alias(libs.plugins.disturbme.hilt)
    alias(libs.plugins.room)
}

android {
    namespace = "com.devzakaria.disturbme.core.database"

    // Migration tests read the exported schemas from assets. Debug only: release builds never contain them.
    sourceSets {
        getByName("debug").assets.directories.add("$projectDir/schemas")
    }
}

room {
    // Every schema version is exported and committed, so migrations can be tested.
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    api(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.room.testing)
}
