package vf

import com.android.build.api.dsl.CompileOptions
import com.android.build.api.dsl.DefaultConfig
import com.android.build.api.dsl.Lint
import com.android.build.api.dsl.TestOptions
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType

/** Settings shared by every Android module (application and library). */
internal fun Project.configureAndroidCommon(
    defaultConfig: DefaultConfig,
    compileOptions: CompileOptions,
    lint: Lint,
    testOptions: TestOptions,
) {
    val javaVersion = JavaVersion.toVersion(libs.version("jvmTarget"))
    defaultConfig.minSdk = libs.version("minSdk").toInt()
    defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    compileOptions.sourceCompatibility = javaVersion
    compileOptions.targetCompatibility = javaVersion
    testOptions.unitTests.isIncludeAndroidResources = true
    // Gradle Managed Device: tablet emulator used by the instrumented workflow (DEVELOPMENT.md §1.4).
    testOptions.managedDevices.localDevices.create("pixelTabletApi34") {
        device = "Pixel Tablet"
        apiLevel = 34
        systemImageSource = "aosp-atd"
    }
    lint.apply {
        targetSdk = libs.version("targetSdk").toInt()
        abortOnError = true
        warningsAsErrors = false
        xmlReport = true
        sarifReport = true
        disable += setOf("GradleDependency", "AndroidGradlePluginVersion", "NewerVersionAvailable")
    }
    tasks.withType<Test>().configureEach {
        // Android unit tests run on JUnit 4 (Robolectric); pure JVM modules use JUnit 5.
        maxHeapSize = "2g"
    }
    dependencies {
        add("testImplementation", libs.lib("junit4"))
        add("testImplementation", libs.lib("assertk"))
        add("androidTestImplementation", libs.lib("androidx-test-ext-junit"))
        add("androidTestImplementation", libs.lib("androidx-test-runner"))
    }
    enforceModuleRules()
}
