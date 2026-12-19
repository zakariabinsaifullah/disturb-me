package com.devzakaria.disturbme.buildlogic

import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.KotlinBaseExtension

/** Settings shared by the app and every Android library module. */
internal fun Project.configureKotlinAndroid(extension: CommonExtension) {
    extension.apply {
        compileSdk = libs.version("compileSdk").toInt()
        compileSdkMinor = libs.version("compileSdkMinor").toInt()
        defaultConfig.minSdk = libs.version("minSdk").toInt()

        compileOptions.sourceCompatibility = JavaVersion.VERSION_17
        compileOptions.targetCompatibility = JavaVersion.VERSION_17

        testOptions.unitTests.isReturnDefaultValues = true
        // Robolectric (Compose UI and screenshot tests on the JVM) needs Android resources.
        testOptions.unitTests.isIncludeAndroidResources = true

        lint.apply {
            abortOnError = true
            checkDependencies = false
            // Every visible string must come from resources and exist in English and Bangla.
            error += setOf("HardcodedText", "MissingTranslation", "ExtraTranslation", "SetTextI18n")
        }
    }

    configureKotlinJvm()
    addBaseTestDependencies()
}

/** The JDK used to compile every module (CI uses the same version). */
private const val JAVA_TOOLCHAIN_VERSION = 17

internal fun Project.configureKotlinJvm() {
    extensions.configure<KotlinBaseExtension> {
        jvmToolchain(JAVA_TOOLCHAIN_VERSION)
    }
}

internal fun Project.addBaseTestDependencies() {
    // Modules get their first tests in the phase that fills them; an empty test suite is not an error.
    tasks.withType<Test>().configureEach {
        failOnNoDiscoveredTests.set(false)
    }
    dependencies {
        add("testImplementation", libs.library("junit"))
        add("testImplementation", libs.library("truth"))
        add("testImplementation", libs.library("turbine"))
        add("testImplementation", libs.library("mockk"))
        add("testImplementation", libs.library("kotlinx-coroutines-test"))
    }
}
