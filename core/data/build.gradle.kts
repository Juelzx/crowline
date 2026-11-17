plugins {
    alias(libs.plugins.crowline.android.library)
    alias(libs.plugins.crowline.hilt)
}

dependencies {
    api(projects.core.domain)
    implementation(projects.core.database)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
}
