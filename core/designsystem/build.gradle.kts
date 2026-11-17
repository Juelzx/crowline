plugins {
    alias(libs.plugins.crowline.android.library.compose)
}

dependencies {
    api(projects.core.model)
    api(libs.androidx.compose.material3)
}
