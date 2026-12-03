package vf

import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.ProjectDependency

/**
 * Enforces the module dependency rules from docs/DEVELOPMENT.md §1.3:
 * - `:feature:*` must not depend on another `:feature:*`.
 * - `:core:geometry` depends on no other project module.
 * - `:core:model` may depend only on `:core:geometry`.
 * - `:core:*` and `:library:*` must not depend on `:feature:*` or `:app`.
 */
internal fun Project.enforceModuleRules() {
    afterEvaluate {
        val deps =
            configurations
                .flatMap { config -> config.dependencies.withType(ProjectDependency::class.java) }
                .map { it.path }
                .filter { it != path }
                .toSet()
        val violations = moduleRuleViolations(path, deps)
        if (violations.isNotEmpty()) {
            throw GradleException(
                "Module dependency rules violated in $path:\n" +
                    violations.joinToString("\n") { "  - $it" },
            )
        }
    }
}

internal fun moduleRuleViolations(module: String, dependencies: Set<String>): List<String> =
    buildList {
        if (module.startsWith(":feature:")) {
            dependencies
                .filter { it.startsWith(":feature:") }
                .forEach { add("feature modules must not depend on other feature modules ($it)") }
        }
        if (module == ":core:geometry") {
            dependencies.forEach { add(":core:geometry must not depend on project modules ($it)") }
        }
        if (module == ":core:model") {
            dependencies
                .filter { it != ":core:geometry" }
                .forEach { add(":core:model may depend only on :core:geometry ($it)") }
        }
        if (module.startsWith(":core:") || module.startsWith(":library:")) {
            dependencies
                .filter { it.startsWith(":feature:") || it == ":app" }
                .forEach { add("$module must not depend on $it") }
        }
    }
