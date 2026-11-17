plugins {
    alias(libs.plugins.crowline.android.library.compose)
}

dependencies {
    api(projects.core.model)
    implementation(libs.maplibre.android.sdk)
    implementation(libs.androidx.lifecycle.runtime.compose)
}
