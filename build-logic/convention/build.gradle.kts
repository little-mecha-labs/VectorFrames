plugins {
    `kotlin-dsl`
}

group = "com.littlemechalabs.vectorframes.buildlogic"

kotlin {
    jvmToolchain(
        libs.versions.javaToolchain
            .get()
            .toInt(),
    )
}

dependencies {
    compileOnly(libs.android.gradle.plugin)
    compileOnly(libs.kotlin.gradle.plugin)
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "vf.android.application"
            implementationClass = "vf.AndroidApplicationConventionPlugin"
        }
        register("androidLibrary") {
            id = "vf.android.library"
            implementationClass = "vf.AndroidLibraryConventionPlugin"
        }
        register("androidCompose") {
            id = "vf.android.compose"
            implementationClass = "vf.AndroidComposeConventionPlugin"
        }
        register("androidHilt") {
            id = "vf.android.hilt"
            implementationClass = "vf.AndroidHiltConventionPlugin"
        }
        register("jvmLibrary") {
            id = "vf.jvm.library"
            implementationClass = "vf.JvmLibraryConventionPlugin"
        }
    }
}
