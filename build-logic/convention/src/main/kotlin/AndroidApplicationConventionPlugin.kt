import com.android.build.api.dsl.ApplicationExtension
import io.github.juelzx.crowline.buildlogic.CrowlineSdk
import io.github.juelzx.crowline.buildlogic.configureAndroidCompose
import io.github.juelzx.crowline.buildlogic.configureKotlinAndroid
import io.github.juelzx.crowline.buildlogic.libs
import io.github.juelzx.crowline.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("android-application"))

        extensions.configure<ApplicationExtension> {
            configureKotlinAndroid(this)
            configureAndroidCompose(this)
            defaultConfig.targetSdk = CrowlineSdk.TARGET
        }
    }
}
