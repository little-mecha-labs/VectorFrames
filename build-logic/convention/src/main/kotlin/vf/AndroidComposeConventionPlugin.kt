package vf

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** Adds Jetpack Compose to an Android module. Apply after vf.android.application / vf.android.library. */
class AndroidComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            pluginManager.apply(libs.pluginId("kotlin-compose"))
            extensions.findByType(ApplicationExtension::class.java)?.buildFeatures?.compose = true
            extensions.findByType(LibraryExtension::class.java)?.buildFeatures?.compose = true
            dependencies {
                val bom = platform(libs.lib("compose-bom"))
                add("implementation", bom)
                add("androidTestImplementation", bom)
                add("testImplementation", bom)
                add("implementation", libs.lib("compose-ui"))
                add("implementation", libs.lib("compose-ui-graphics"))
                add("implementation", libs.lib("compose-ui-tooling-preview"))
                add("implementation", libs.lib("compose-material3"))
                add("debugImplementation", libs.lib("compose-ui-tooling"))
                add("debugImplementation", libs.lib("compose-ui-test-manifest"))
                add("testImplementation", libs.lib("compose-ui-test-junit4"))
                add("testImplementation", libs.lib("robolectric"))
                add("androidTestImplementation", libs.lib("compose-ui-test-junit4"))
            }
        }
}
