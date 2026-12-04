import java.util.Properties

plugins {
    alias(libs.plugins.vf.android.application)
    alias(libs.plugins.vf.android.compose)
    alias(libs.plugins.vf.android.hilt)
    alias(libs.plugins.kotlin.serialization)
}

/**
 * App version (DEVELOPMENT.md §3.1): versionName comes from version.txt, which release-please
 * updates. versionCode = MAJOR*1_000_000 + MINOR*10_000 + PATCH*100 + BUILD, where BUILD (0–99)
 * counts re-uploads of the same version and is passed by CI with -PversionBuild=N.
 */
val appVersionName = rootProject.file("version.txt").readText().trim()
val appVersionCode: Int =
    run {
        val (major, minor, patch) = appVersionName.substringBefore('-').split('.').map(String::toInt)
        val build = (findProperty("versionBuild") as String?)?.toInt() ?: 0
        require(build in 0..99) { "versionBuild must be 0..99" }
        major * 1_000_000 + minor * 10_000 + patch * 100 + build
    }

/** Upload-key signing from environment variables set by the release workflow (DEVELOPMENT.md §4.2). */
val releaseSigning: Properties? =
    System.getenv("VF_UPLOAD_STORE_FILE")?.let { storeFile ->
        Properties().apply {
            setProperty("storeFile", storeFile)
            setProperty("storePassword", System.getenv("VF_UPLOAD_STORE_PASSWORD"))
            setProperty("keyAlias", System.getenv("VF_UPLOAD_KEY_ALIAS"))
            setProperty("keyPassword", System.getenv("VF_UPLOAD_KEY_PASSWORD"))
        }
    }

android {
    namespace = "com.littlemechalabs.vectorframes"

    defaultConfig {
        applicationId = "com.littlemechalabs.vectorframes"
        versionName = appVersionName
        versionCode = appVersionCode
    }

    signingConfigs {
        if (releaseSigning != null) {
            create("upload") {
                storeFile = file(releaseSigning.getProperty("storeFile"))
                storePassword = releaseSigning.getProperty("storePassword")
                keyAlias = releaseSigning.getProperty("keyAlias")
                keyPassword = releaseSigning.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("upload")
        }
    }

    buildFeatures {
        buildConfig = true
    }

    // The encrypted dependency report is for Google Play: keep it in bundles, drop it from APKs.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = true
    }
}

dependencies {
    implementation(projects.core.ui)
    implementation(projects.core.data)
    implementation(projects.feature.home)
    implementation(projects.feature.editor)
    implementation(projects.feature.export)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.timber)

    androidTestImplementation(libs.compose.ui.test.junit4)
}
