package vf

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

/** Pure Kotlin/JVM module (no Android classes): core:model, core:geometry, core:io, library:wireframe. */
class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            pluginManager.apply(libs.pluginId("kotlin-jvm"))
            pluginManager.apply(libs.pluginId("kover"))
            extensions.configure<KotlinJvmProjectExtension> {
                jvmToolchain(libs.version("javaToolchain").toInt())
                compilerOptions {
                    jvmTarget.set(JvmTarget.fromTarget(libs.version("jvmTarget")))
                    allWarningsAsErrors.set(true)
                }
            }
            extensions.configure<org.gradle.api.plugins.JavaPluginExtension> {
                val version =
                    org.gradle.api.JavaVersion
                        .toVersion(libs.version("jvmTarget"))
                sourceCompatibility = version
                targetCompatibility = version
            }
            tasks.withType<Test>().configureEach { useJUnitPlatform() }
            dependencies {
                add("testImplementation", platform(libs.lib("junit5-bom")))
                add("testImplementation", libs.lib("junit5-jupiter"))
                add("testRuntimeOnly", libs.lib("junit5-launcher"))
                add("testImplementation", libs.lib("assertk"))
                add("testImplementation", libs.lib("kotest-property"))
            }
            enforceModuleRules()
        }
}
