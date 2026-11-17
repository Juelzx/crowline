import io.gitlab.arturbosch.detekt.Detekt

// Top-level build file. All plugins are declared here (apply false) so they share
// one classloader; modules configure themselves via the convention plugins in build-logic.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.room) apply false
    // Detekt runs once from the root over all modules. Applying it per Android module
    // is avoided because detekt 1.23 does not support AGP 9's variant API.
    alias(libs.plugins.detekt)
}

detekt {
    buildUponDefaultConfig = true
    parallel = true
    config.setFrom(files("config/detekt/detekt.yml"))
}

tasks.withType<Detekt>().configureEach {
    setSource(files(projectDir))
    include("**/src/**/*.kt", "**/*.gradle.kts")
    exclude("**/build/**", "**/.gradle/**")
    reports {
        html.required.set(true)
        xml.required.set(false)
        sarif.required.set(true)
        txt.required.set(false)
        md.required.set(false)
    }
}

// detekt 1.23.x is compiled against Kotlin 2.0.21; keep its own classpath on that version.
configurations.matching { it.name == "detekt" }.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.jetbrains.kotlin") useVersion("2.0.21")
    }
}
