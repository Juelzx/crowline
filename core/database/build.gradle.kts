plugins {
    alias(libs.plugins.crowline.android.library)
    alias(libs.plugins.crowline.android.room)
    alias(libs.plugins.crowline.hilt)
}

dependencies {
    implementation(projects.core.model)
}
