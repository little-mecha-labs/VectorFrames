plugins {
    alias(libs.plugins.vf.android.library)
    alias(libs.plugins.vf.android.compose)
    alias(libs.plugins.vf.android.hilt)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.roborazzi)
}

dependencies {
    implementation(projects.core.ui)
    implementation(projects.core.data)
    implementation(projects.core.render)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(projects.library.wireframe)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.kotlinx.coroutines.test)
}

roborazzi {
    // Reference images are committed next to the tests (see CONTRIBUTING.md).
    outputDir.set(file("src/test/screenshots"))
}
