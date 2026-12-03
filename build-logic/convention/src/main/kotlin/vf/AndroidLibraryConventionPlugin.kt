package vf

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            pluginManager.apply("com.android.library")
            extensions.configure<LibraryExtension> {
                compileSdk = libs.version("compileSdk").toInt()
            compileSdkMinor = libs.version("compileSdkMinor").toInt()
                // Namespace follows the module path: :core:ui -> com.littlemechalabs.vectorframes.core.ui
                namespace = "com.littlemechalabs.vectorframes" + path.replace(':', '.')
                testOptions.targetSdk = libs.version("targetSdk").toInt()
                configureAndroidCommon(defaultConfig, compileOptions, lint, testOptions)
            }
        }
}
