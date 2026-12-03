plugins {
    alias(libs.plugins.vf.android.library)
}

dependencies {
    api(projects.core.model)
    implementation(projects.core.io)
    implementation(libs.kotlinx.coroutines.core)
    testImplementation(libs.kotlinx.coroutines.test)
}
