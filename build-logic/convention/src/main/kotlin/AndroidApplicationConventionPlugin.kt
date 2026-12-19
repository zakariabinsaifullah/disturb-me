import com.android.build.api.dsl.ApplicationExtension
import com.devzakaria.disturbme.buildlogic.configureAndroidCompose
import com.devzakaria.disturbme.buildlogic.configureKotlinAndroid
import com.devzakaria.disturbme.buildlogic.libs
import com.devzakaria.disturbme.buildlogic.version
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/** The `:app` module. Kotlin support is built into AGP 9, so kotlin-android is not applied. */
class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.application")

        extensions.configure<ApplicationExtension> {
            configureKotlinAndroid(this)
            configureAndroidCompose(this)
            defaultConfig.targetSdk = libs.version("targetSdk").toInt()
            testOptions.animationsDisabled = true
        }
    }
}
