plugins {
    alias(libs.plugins.crowline.android.feature)
}

dependencies {
    implementation(projects.core.map)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
}
