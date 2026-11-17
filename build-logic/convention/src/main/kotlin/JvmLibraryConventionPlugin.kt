import io.github.juelzx.crowline.buildlogic.configureKotlinJvm
import io.github.juelzx.crowline.buildlogic.libs
import io.github.juelzx.crowline.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project

/** Pure Kotlin module without Android dependencies; kept KMP-ready. */
class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("kotlin-jvm"))
        configureKotlinJvm()
    }
}
