import com.android.build.api.dsl.LibraryExtension
import com.devzakaria.disturbme.buildlogic.configureAndroidCompose
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/** An Android library module with Compose UI. */
class AndroidLibraryComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("disturbme.android.library")

        extensions.configure<LibraryExtension> {
            configureAndroidCompose(this)
        }
    }
}
