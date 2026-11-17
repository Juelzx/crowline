import com.android.build.api.dsl.LibraryExtension
import io.github.juelzx.crowline.buildlogic.CrowlineSdk
import io.github.juelzx.crowline.buildlogic.configureKotlinAndroid
import io.github.juelzx.crowline.buildlogic.libs
import io.github.juelzx.crowline.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("android-library"))

        extensions.configure<LibraryExtension> {
            configureKotlinAndroid(this)
            lint.targetSdk = CrowlineSdk.TARGET
            testOptions.targetSdk = CrowlineSdk.TARGET
            // Each module gets its own namespace derived from its path, e.g. :core:data -> ...core.data
            namespace = "io.github.juelzx.crowline" + path.replace(':', '.')
        }
    }
}
