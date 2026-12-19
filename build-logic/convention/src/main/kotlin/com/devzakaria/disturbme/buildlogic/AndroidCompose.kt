package com.devzakaria.disturbme.buildlogic

import com.android.build.api.dsl.CommonExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** Turns on Compose and adds the Compose, Robolectric and Roborazzi (screenshot test) dependencies. */
internal fun Project.configureAndroidCompose(extension: CommonExtension) {
    pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
    pluginManager.apply("io.github.takahirom.roborazzi")

    extension.buildFeatures.compose = true

    dependencies {
        val bom = platform(libs.library("androidx-compose-bom"))
        add("implementation", bom)
        add("implementation", libs.library("androidx-compose-ui"))
        add("implementation", libs.library("androidx-compose-ui-graphics"))
        add("implementation", libs.library("androidx-compose-ui-tooling-preview"))
        add("implementation", libs.library("androidx-compose-material3"))
        add("debugImplementation", libs.library("androidx-compose-ui-tooling"))
        add("debugImplementation", libs.library("androidx-compose-ui-test-manifest"))

        add("testImplementation", bom)
        add("testImplementation", libs.library("androidx-compose-ui-test-junit4"))
        add("testImplementation", libs.library("robolectric"))
        add("testImplementation", libs.library("androidx-test-core"))
        add("testImplementation", libs.library("roborazzi"))
        add("testImplementation", libs.library("roborazzi-compose"))
        add("testImplementation", libs.library("roborazzi-junit-rule"))

        add("androidTestImplementation", bom)
        add("androidTestImplementation", libs.library("androidx-compose-ui-test-junit4"))
        add("androidTestImplementation", libs.library("androidx-test-junit"))
        add("androidTestImplementation", libs.library("androidx-test-runner"))
    }
}
