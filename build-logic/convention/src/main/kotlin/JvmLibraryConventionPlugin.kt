import com.devzakaria.disturbme.buildlogic.addBaseTestDependencies
import com.devzakaria.disturbme.buildlogic.configureKotlinJvm
import org.gradle.api.Plugin
import org.gradle.api.Project

/** A pure Kotlin module with no Android dependency (fast tests on the JVM). */
class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.jvm")
        configureKotlinJvm()
        addBaseTestDependencies()
    }
}
