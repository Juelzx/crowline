plugins {
    alias(libs.plugins.crowline.android.library)
    alias(libs.plugins.crowline.hilt)
}

dependencies {
    implementation(projects.core.domain)
    implementation(libs.play.services.location)
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    // Only the JSON tree API, so no serialization compiler plugin is needed.
    implementation(libs.kotlinx.serialization.json)
}
