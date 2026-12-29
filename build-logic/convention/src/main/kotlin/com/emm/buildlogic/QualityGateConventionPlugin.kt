package com.emm.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.artifacts.Configuration
import org.gradle.api.artifacts.ProjectDependency
import org.gradle.api.file.FileCollection
import org.gradle.api.tasks.TaskProvider
import org.gradle.kotlin.dsl.create
import org.gradle.kotlin.dsl.register
import org.gradle.language.base.plugins.LifecycleBasePlugin

class QualityGateConventionPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        val boundaries: TaskProvider<CheckModuleBoundariesTask> = target.registerBoundaryCheck()
        val composeFree: TaskProvider<CheckComposeFreeViewModelsTask> = target.registerComposeCheck()
        val snapshots: TaskProvider<CheckSqlDelightSnapshotsTask> = target.registerSnapshotCheck()
        val lazyKeys: TaskProvider<CheckLazyListKeysTask> = target.registerLazyKeyCheck()
        val comments: TaskProvider<CheckKotlinCommentsTask> = target.registerCommentCheck()

        target.tasks.register(GATE_TASK) {
            group = LifecycleBasePlugin.VERIFICATION_GROUP
            description =
                "Runs every check that must pass before pushing: " +
                    "detekt, compileDebugAndroidTestKotlin, compileReleaseKotlin, verifySqlDelightMigration, " +
                    ":build-logic:convention:test on the root, " +
                    "checkKotlinComments, which on the root also reads build-logic, " +
                    "checkModuleBoundaries, checkComposeFreeViewModels, checkSqlDelightSnapshots, " +
                    "checkLazyListKeys and validateDebugScreenshotTest where justchill.screenshot applies, " +
                    "the unit tests the library plugins name (test where justchill.jvm.library applies), " +
                    "plus the tests, the devDebug screenshot " +
                    "validation and the prodRelease compile :androidApp adds. " +
                    "Invoked by CI."

            dependsOn(boundaries, composeFree, snapshots, lazyKeys, comments)
            dependsOn(target.provider { target.tasks.names.filter(::gates).map(target.tasks::named) })

            if (target.isRootWithoutCrossProjectAccess()) {
                dependsOn(target.gradle.includedBuild(BUILD_LOGIC_BUILD).task(TEST_TASK))
            }
        }
    }

    private fun Project.isRootWithoutCrossProjectAccess(): Boolean = parent == null

    private fun gates(taskName: String): Boolean =
        taskName in COMPILE_GATE_TASKS ||
            taskName in SCHEMA_GATE_TASKS ||
            taskName == DetektConventionPlugin.TASK ||
            taskName == ScreenshotConventionPlugin.VALIDATE_TASK

    private fun Project.registerBoundaryCheck(): TaskProvider<CheckModuleBoundariesTask> =
        tasks.register<CheckModuleBoundariesTask>(BOUNDARY_TASK) {
            group = LifecycleBasePlugin.VERIFICATION_GROUP
            description = "Fails when this module declares a dependency ADR 015 does not allow."
            modulePath.set(this@registerBoundaryCheck.path)
            dependencyPaths.set(provider { declaredProjectDependencies(tests = false) })
            testDependencyPaths.set(provider { declaredProjectDependencies(tests = true) })
            jvmLibrary.set(provider { pluginManager.hasPlugin(JVM_LIBRARY_PLUGIN) })
            report.set(layout.buildDirectory.file("reports/$BOUNDARY_TASK.txt"))
        }

    private fun Project.registerComposeCheck(): TaskProvider<CheckComposeFreeViewModelsTask> =
        tasks.register<CheckComposeFreeViewModelsTask>(COMPOSE_TASK) {
            group = LifecycleBasePlugin.VERIFICATION_GROUP
            description = "Fails when a ViewModel or UiState source of this module imports Compose."
            sources.from(composeFreeSources())
            report.set(layout.buildDirectory.file("reports/$COMPOSE_TASK.txt"))
        }

    private fun Project.registerSnapshotCheck(): TaskProvider<CheckSqlDelightSnapshotsTask> {
        val extension: SqlDelightSnapshotsExtension =
            extensions.create<SqlDelightSnapshotsExtension>(SNAPSHOT_EXTENSION)
        return tasks.register<CheckSqlDelightSnapshotsTask>(SNAPSHOT_TASK) {
            group = LifecycleBasePlugin.VERIFICATION_GROUP
            description =
                "Fails when a .sqm of this module has no schema snapshot, a snapshot has no migration, " +
                    "or a pinned floor finds neither."
            modulePath.set(this@registerSnapshotCheck.path)
            migrationsDirectory.set(SQLDELIGHT_DIRECTORY)
            snapshotsDirectory.set(SqlDelightConventionPlugin.SCHEMA_DIRECTORY)
            migrations.from(fileTree(SQLDELIGHT_DIRECTORY) { include(MIGRATION_SOURCES) })
            snapshots.from(fileTree(SqlDelightConventionPlugin.SCHEMA_DIRECTORY) { include(SNAPSHOT_SOURCES) })
            floor.set(extension.floor)
            report.set(layout.buildDirectory.file("reports/$SNAPSHOT_TASK.txt"))
        }
    }

    private fun Project.registerLazyKeyCheck(): TaskProvider<CheckLazyListKeysTask> =
        tasks.register<CheckLazyListKeysTask>(LAZY_KEY_TASK) {
            group = LifecycleBasePlugin.VERIFICATION_GROUP
            description =
                "Fails when a LazyList key of this module passes an id whose type this module " +
                    "declares as a value class instead of its underlying primitive. It sees only " +
                    "this module's production sources, so a key whose row model another module " +
                    "declares is skipped, `Type::property` included. So is a key built from " +
                    "anything but `it.<property>` or `Type::property`, and one whose owner is " +
                    "unresolvable while the property name is declared more than once here, a " +
                    "single declaration elsewhere in the module being taken as the owner when " +
                    "there is exactly one. The report file counts the key sites found, evaluated " +
                    "and rejected, over every `key =` argument and not LazyList ones alone."
            sources.from(lazyKeySources())
            report.set(layout.buildDirectory.file("reports/$LAZY_KEY_TASK.txt"))
        }

    private fun Project.registerCommentCheck(): TaskProvider<CheckKotlinCommentsTask> =
        tasks.register<CheckKotlinCommentsTask>(COMMENT_TASK) {
            group = LifecycleBasePlugin.VERIFICATION_GROUP
            description =
                "Fails when a Kotlin source or script of this module, test sources included, holds a " +
                    "comment other than a // alone on up to three consecutive lines. " +
                    "On the root it also reads the scripts and sources of build-logic."
            sources.from(commentSources())
            report.set(layout.buildDirectory.file("reports/$COMMENT_TASK.txt"))
        }

    private fun Project.declaredProjectDependencies(tests: Boolean): Set<String> = configurations
        .filter { it.isTestConfiguration() == tests }
        .flatMap { it.dependencies }
        .filterIsInstance<ProjectDependency>()
        .map { it.path }
        .filterNot { it == path }
        .toSet()

    private fun Project.composeFreeSources(): FileCollection =
        fileTree(SOURCE_DIRECTORY) { include(VIEW_MODEL_SOURCES, UI_STATE_SOURCES) }

    private fun Project.lazyKeySources(): FileCollection =
        fileTree(SOURCE_DIRECTORY) {
            include(KOTLIN_SOURCES)
            exclude(TEST_SOURCE_SETS)
        }

    private fun Project.commentSources(): FileCollection {
        val own: FileCollection = fileTree(projectDir) { include(MODULE_KOTLIN) }
        if (!isRootWithoutCrossProjectAccess()) return own
        return own + fileTree(BUILD_LOGIC_BUILD) { include(MODULE_KOTLIN + INCLUDED_MODULE_KOTLIN) }
    }

    companion object {
        const val GATE_TASK: String = "qualityGate"
        const val BOUNDARY_TASK: String = "checkModuleBoundaries"
        const val COMPOSE_TASK: String = "checkComposeFreeViewModels"
        const val SNAPSHOT_TASK: String = "checkSqlDelightSnapshots"
        const val LAZY_KEY_TASK: String = "checkLazyListKeys"
        const val COMMENT_TASK: String = "checkKotlinComments"
        const val SNAPSHOT_EXTENSION: String = "sqlDelightSnapshots"

        private const val BUILD_LOGIC_BUILD: String = "build-logic"
        private const val TEST_TASK: String = ":convention:test"
        private const val JVM_LIBRARY_PLUGIN: String = "justchill.jvm.library"
        private val TEST_CONFIGURATION_PREFIXES: List<String> = listOf("test", "androidTest")

        private fun Configuration.isTestConfiguration(): Boolean =
            TEST_CONFIGURATION_PREFIXES.any { prefix -> name.startsWith(prefix) }
        private const val SOURCE_DIRECTORY: String = "src"
        private const val VIEW_MODEL_SOURCES: String = "**/*ViewModel.kt"
        private const val UI_STATE_SOURCES: String = "**/*UiState.kt"
        private const val KOTLIN_SOURCES: String = "**/*.kt"
        private val MODULE_KOTLIN: List<String> = listOf("*.kts", "src/**/*.kt", "src/**/*.kts")
        private val INCLUDED_MODULE_KOTLIN: List<String> = MODULE_KOTLIN.map { pattern -> "*/$pattern" }
        private val TEST_SOURCE_SETS: List<String> = listOf("test*/**", "androidTest*/**")
        private const val SQLDELIGHT_DIRECTORY: String = "src/main/sqldelight"
        private const val MIGRATION_SOURCES: String = "**/*.sqm"
        private const val SNAPSHOT_SOURCES: String = "*.db"

        val COMPILE_GATE_TASKS: Set<String> = setOf(
            "compileDebugAndroidTestKotlin",
            "compileReleaseKotlin",
        )

        val SCHEMA_GATE_TASKS: Set<String> = setOf("verifySqlDelightMigration")
    }
}
