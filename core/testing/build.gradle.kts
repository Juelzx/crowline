plugins {
    alias(libs.plugins.crowline.jvm.library)
}

// Shared fakes and test rules; used only from test source sets.
dependencies {
    api(projects.core.domain)
    api(libs.kotlinx.coroutines.test)
    api(libs.junit)
}
