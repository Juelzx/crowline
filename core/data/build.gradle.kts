plugins {
    alias(libs.plugins.crowline.android.library)
    alias(libs.plugins.crowline.hilt)
}

dependencies {
    api(projects.core.domain)
    implementation(projects.core.database)
    implementation(libs.androidx.datastore.preferences)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
}
