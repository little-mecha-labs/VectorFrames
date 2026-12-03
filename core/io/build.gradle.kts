plugins {
    alias(libs.plugins.vf.jvm.library)
}

dependencies {
    api(projects.core.model)
}

kover {
    reports {
        verify {
            rule { minBound(80) }
        }
    }
}
