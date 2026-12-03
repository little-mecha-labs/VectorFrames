plugins {
    alias(libs.plugins.vf.jvm.library)
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.kotlinx.coroutines.test)
}

kover {
    reports {
        verify {
            rule { minBound(80) }
        }
    }
}
