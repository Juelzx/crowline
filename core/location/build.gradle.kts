plugins {
    alias(libs.plugins.crowline.android.library)
    alias(libs.plugins.crowline.hilt)
}

dependencies {
    implementation(projects.core.domain)
    implementation(libs.play.services.location)
    implementation(libs.kotlinx.coroutines.android)
}
