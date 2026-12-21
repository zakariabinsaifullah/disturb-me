import java.util.Properties

plugins {
    alias(libs.plugins.disturbme.android.application)
    alias(libs.plugins.disturbme.hilt)
    alias(libs.plugins.kotlin.serialization)
}

// Release signing comes from keystore.properties (git-ignored) or CI environment variables.
// See keystore.properties.example. Without it, release builds are produced unsigned.
val keystoreProps = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun signingValue(key: String, env: String): String? = keystoreProps.getProperty(key) ?: System.getenv(env)

android {
    // Permanent once the app is on Google Play: never change namespace or applicationId after the first upload.
    namespace = "com.devzakaria.disturbme"

    defaultConfig {
        applicationId = "com.devzakaria.disturbme"
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("boolean", "SHOW_DEBUG_MENU", "false")
    }

    signingConfigs {
        val storeFilePath = signingValue("storeFile", "DM_KEYSTORE_FILE")
        if (storeFilePath != null) {
            create("release") {
                storeFile = file(storeFilePath)
                storePassword = signingValue("storePassword", "DM_KEYSTORE_PASSWORD")
                keyAlias = signingValue("keyAlias", "DM_KEY_ALIAS")
                keyPassword = signingValue("keyPassword", "DM_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            buildConfigField("boolean", "SHOW_DEBUG_MENU", "true")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
        // Release-like build (R8 on) that installs beside the Play version and keeps the debug menu.
        create("staging") {
            initWith(getByName("release"))
            applicationIdSuffix = ".staging"
            versionNameSuffix = "-staging"
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
            buildConfigField("boolean", "SHOW_DEBUG_MENU", "true")
        }
    }

    buildFeatures {
        buildConfig = true
    }

    bundle {
        // The app switches language itself, so every user needs both English and Bangla resources.
        language { enableSplit = false }
    }

    androidResources {
        // Builds the per-app language list (Android 13+ system settings) from the values-* folders.
        generateLocaleConfig = true
    }
}

dependencies {
    implementation(projects.core.common)
    implementation(projects.core.designsystem)
    implementation(projects.core.ui)
    implementation(projects.core.model)
    implementation(projects.core.data)

    implementation(projects.feature.onboarding)
    implementation(projects.feature.home)
    implementation(projects.feature.prayer)
    implementation(projects.feature.rules)
    implementation(projects.feature.insights)
    implementation(projects.feature.settings)

    implementation(projects.engine.scheduler)
    implementation(projects.engine.prayer)
    implementation(projects.engine.monitor)
    implementation(projects.engine.disturb)
    implementation(projects.engine.strictness)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(projects.core.testing)
    testImplementation(libs.hilt.android.testing)
    kspTest(libs.hilt.compiler)
    testImplementation(libs.androidx.room.testing)
    testImplementation(projects.core.database)
    testImplementation(projects.core.datastore)
    testImplementation(libs.androidx.datastore.preferences)
}
