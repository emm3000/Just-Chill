package com.emm.buildlogic

import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.TaskOutcome
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GateCheckTest {

    @get:Rule
    val temporaryFolder: TemporaryFolder = TemporaryFolder()

    private val fixture: ConventionPluginFixture
        get() = ConventionPluginFixture(temporaryFolder.root)

    @Test
    fun `every edge ADR 015 and ADR 025 allow passes the boundary check`() {
        val modules: Map<String, String> = mapOf(
            ":androidApp" to module(
                ":feature:loan",
                ":core:backup",
                ":core:database",
                ":core:ui",
                ":core:presentation",
                ":core:domain",
            ),
            ":core:backup" to module(":core:domain"),
            ":core:database" to module(":core:domain"),
            ":feature:loan" to module(":core:domain", ":core:presentation", ":core:ui"),
            ":core:ui" to module(":core:domain", ":core:presentation"),
            ":core:presentation" to module(":core:domain"),
            ":core:domain" to jvmModule(),
            ":core:testing" to jvmModule(":core:domain"),
        )

        val result: BuildResult = fixture.check(task = BOUNDARY_TASK, modules = modules)

        modules.keys.forEach { path -> assertSucceeded(result, "$path:$BOUNDARY_TASK") }
    }

    @Test
    fun `core presentation that depends on core ui fails the boundary check`() {
        val output: String = fixture.checkAndFail(
            task = ":core:presentation:$BOUNDARY_TASK",
            modules = mapOf(
                ":core:presentation" to module(":core:ui"),
                ":core:ui" to module(),
            ),
        )

        assertTrue(output.contains(":core:presentation depends on :core:ui"), output)
    }

    @Test
    fun `core ui that depends on anything but core domain and core presentation fails the boundary check`() {
        val output: String = fixture.checkAndFail(
            task = ":core:ui:$BOUNDARY_TASK",
            modules = mapOf(
                ":core:ui" to module(":core:testing"),
                ":core:testing" to jvmModule(),
            ),
        )

        assertTrue(output.contains(":core:ui depends on :core:testing"), output)
    }

    @Test
    fun `a feature that depends on another feature fails the boundary check`() {
        val output: String = fixture.checkAndFail(
            task = ":feature:loan:$BOUNDARY_TASK",
            modules = mapOf(
                ":feature:loan" to module(":feature:report"),
                ":feature:report" to module(),
            ),
        )

        assertTrue(output.contains(":feature:loan depends on :feature:report"), output)
    }

    @Test
    fun `a forbidden edge declared in a test configuration fails the boundary check`() {
        val output: String = fixture.checkAndFail(
            task = ":feature:loan:$BOUNDARY_TASK",
            modules = mapOf(
                ":feature:loan" to module(testDependencies = arrayOf(":feature:report")),
                ":feature:report" to module(),
            ),
        )

        assertTrue(output.contains(":feature:loan depends on :feature:report"), output)
    }

    @Test
    fun `a feature that takes the fixtures module in its host and instrumented tests passes the boundary check`() {
        val result: BuildResult = fixture.check(
            task = ":feature:loan:$BOUNDARY_TASK",
            modules = mapOf(
                ":feature:loan" to module(
                    testDependencies = arrayOf(":core:testing"),
                    instrumentedTestDependencies = arrayOf(":core:testing"),
                ),
                ":core:testing" to jvmModule(),
            ),
        )

        assertSucceeded(result, ":feature:loan:$BOUNDARY_TASK")
    }

    @Test
    fun `a feature that ships the fixtures module in production fails the boundary check`() {
        val output: String = fixture.checkAndFail(
            task = ":feature:loan:$BOUNDARY_TASK",
            modules = mapOf(
                ":feature:loan" to module(":core:testing"),
                ":core:testing" to jvmModule(),
            ),
        )

        assertTrue(output.contains(":feature:loan depends on :core:testing"), output)
    }

    @Test
    fun `a core module that depends on anything but core domain fails the boundary check`() {
        val output: String = fixture.checkAndFail(
            task = ":core:backup:$BOUNDARY_TASK",
            modules = mapOf(
                ":core:backup" to module(":core:ui"),
                ":core:ui" to module(),
            ),
        )

        assertTrue(output.contains(":core:backup depends on :core:ui"), output)
    }

    @Test
    fun `a module outside the three families fails the boundary check`() {
        val output: String = fixture.checkAndFail(
            task = ":legacy:$BOUNDARY_TASK",
            modules = mapOf(":legacy" to module(":core:domain"), ":core:domain" to jvmModule()),
        )

        assertTrue(output.contains(":legacy is neither :androidApp nor a :core: or :feature: module"), output)
    }

    @Test
    fun `core domain on an android plugin fails the boundary check`() {
        val output: String = fixture.checkAndFail(
            task = ":core:domain:$BOUNDARY_TASK",
            modules = mapOf(":core:domain" to """plugins { id("justchill.android.library") }"""),
        )

        assertTrue(output.contains(":core:domain does not apply justchill.jvm.library"), output)
    }

    @Test
    fun `core domain without the jvm library plugin fails the boundary check`() {
        val output: String = fixture.checkAndFail(
            task = ":core:domain:$BOUNDARY_TASK",
            modules = mapOf(":core:domain" to """plugins { id("justchill.quality.gate") }"""),
        )

        assertTrue(output.contains(":core:domain does not apply justchill.jvm.library"), output)
    }

    @Test
    fun `core domain that depends on another module fails the boundary check`() {
        val output: String = fixture.checkAndFail(
            task = ":core:domain:$BOUNDARY_TASK",
            modules = mapOf(":core:domain" to jvmModule(":core:testing"), ":core:testing" to jvmModule()),
        )

        assertTrue(output.contains(":core:domain depends on :core:testing"), output)
    }

    @Test
    fun `core domain on the jvm library plugin passes the boundary check`() {
        val result: BuildResult = fixture.check(
            task = ":core:domain:$BOUNDARY_TASK",
            modules = mapOf(":core:domain" to jvmModule()),
        )

        assertSucceeded(result, ":core:domain:$BOUNDARY_TASK")
    }

    @Test
    fun `a ViewModel or UiState free of compose passes the compose check`() {
        val result: BuildResult = fixture.check(
            task = ":feature:loan:$COMPOSE_TASK",
            modules = mapOf(":feature:loan" to module()),
            sources = mapOf(
                "feature/loan/src/main/kotlin/LoanViewModel.kt" to "package sample\n\nclass LoanViewModel\n",
                "feature/loan/src/main/kotlin/LoanScreen.kt" to COMPOSE_SOURCE,
            ),
        )

        assertSucceeded(result, ":feature:loan:$COMPOSE_TASK")
    }

    @Test
    fun `a UiState that imports compose fails the compose check`() {
        val output: String = fixture.checkAndFail(
            task = ":feature:loan:$COMPOSE_TASK",
            modules = mapOf(":feature:loan" to module()),
            sources = mapOf("feature/loan/src/main/kotlin/LoanUiState.kt" to COMPOSE_SOURCE),
        )

        assertTrue(output.contains("LoanUiState.kt"), output)
    }

    @Test
    fun `a UiState outside the main source set fails the compose check`() {
        val output: String = fixture.checkAndFail(
            task = ":feature:loan:$COMPOSE_TASK",
            modules = mapOf(":feature:loan" to module()),
            sources = mapOf("feature/loan/src/test/kotlin/LoanUiState.kt" to COMPOSE_SOURCE),
        )

        assertTrue(output.contains("src/test/kotlin/LoanUiState.kt"), output)
    }

    @Test
    fun `a ViewModel that imports compose fails the compose check`() {
        val output: String = fixture.checkAndFail(
            task = ":feature:loan:$COMPOSE_TASK",
            modules = mapOf(":feature:loan" to module()),
            sources = mapOf("feature/loan/src/main/kotlin/LoanViewModel.kt" to COMPOSE_VIEW_MODEL_SOURCE),
        )

        assertTrue(output.contains("src/main/kotlin/LoanViewModel.kt"), output)
    }

    @Test
    fun `a migration whose snapshot was never written fails the snapshot check`() {
        val output: String = fixture.checkAndFail(
            task = ":core:database:$SNAPSHOT_TASK",
            modules = mapOf(":core:database" to module(snapshotFloor = 1)),
            sources = mapOf(
                "$MIGRATION_DIRECTORY/0.sqm" to MIGRATION_SOURCE,
                "$MIGRATION_DIRECTORY/1.sqm" to MIGRATION_SOURCE,
                "$SNAPSHOT_DIRECTORY/1.db" to SNAPSHOT_SOURCE,
            ),
        )

        assertTrue(output.contains("1.sqm has no snapshot 2.db"), output)
    }

    @Test
    fun `a migration that ships its snapshot passes the snapshot check`() {
        val result: BuildResult = fixture.check(
            task = ":core:database:$SNAPSHOT_TASK",
            modules = mapOf(":core:database" to module(snapshotFloor = 1)),
            sources = mapOf(
                "$MIGRATION_DIRECTORY/0.sqm" to MIGRATION_SOURCE,
                "$SNAPSHOT_DIRECTORY/1.db" to SNAPSHOT_SOURCE,
            ),
        )

        assertSucceeded(result, ":core:database:$SNAPSHOT_TASK")
    }

    @Test
    fun `the current pinned shape passes the snapshot check`() {
        val migrations: Map<String, String> = (0..5).associate { version ->
            "$MIGRATION_DIRECTORY/$version.sqm" to MIGRATION_SOURCE
        }
        val snapshots: Map<String, String> = (3..6).associate { version ->
            "$SNAPSHOT_DIRECTORY/$version.db" to SNAPSHOT_SOURCE
        }

        val result: BuildResult = fixture.check(
            task = ":core:database:$SNAPSHOT_TASK",
            modules = mapOf(":core:database" to module(snapshotFloor = 3)),
            sources = migrations + snapshots,
        )

        assertSucceeded(result, ":core:database:$SNAPSHOT_TASK")
    }

    @Test
    fun `a snapshot with no migration behind it fails the snapshot check`() {
        val output: String = fixture.checkAndFail(
            task = ":core:database:$SNAPSHOT_TASK",
            modules = mapOf(":core:database" to module(snapshotFloor = 1)),
            sources = mapOf(
                "$MIGRATION_DIRECTORY/0.sqm" to MIGRATION_SOURCE,
                "$SNAPSHOT_DIRECTORY/1.db" to SNAPSHOT_SOURCE,
                "$SNAPSHOT_DIRECTORY/3.db" to SNAPSHOT_SOURCE,
            ),
        )

        assertTrue(output.contains("3.db has no migration 2.sqm"), output)
    }

    @Test
    fun `a committed snapshot deleted above the floor fails the snapshot check`() {
        val migrations: Map<String, String> = (0..5).associate { version ->
            "$MIGRATION_DIRECTORY/$version.sqm" to MIGRATION_SOURCE
        }
        val surviving: Map<String, String> = (4..6).associate { version ->
            "$SNAPSHOT_DIRECTORY/$version.db" to SNAPSHOT_SOURCE
        }

        val output: String = fixture.checkAndFail(
            task = ":core:database:$SNAPSHOT_TASK",
            modules = mapOf(":core:database" to module(snapshotFloor = 3)),
            sources = migrations + surviving,
        )

        assertTrue(output.contains("2.sqm has no snapshot 3.db"), output)
    }

    @Test
    fun `a deleted floor snapshot whose migration was retired fails the snapshot check`() {
        val migrations: Map<String, String> = (3..5).associate { version ->
            "$MIGRATION_DIRECTORY/$version.sqm" to MIGRATION_SOURCE
        }
        val surviving: Map<String, String> = (4..6).associate { version ->
            "$SNAPSHOT_DIRECTORY/$version.db" to SNAPSHOT_SOURCE
        }

        val output: String = fixture.checkAndFail(
            task = ":core:database:$SNAPSHOT_TASK",
            modules = mapOf(":core:database" to module(snapshotFloor = 3)),
            sources = migrations + surviving,
        )

        assertTrue(output.contains("the pinned floor 3.db is missing"), output)
    }

    @Test
    fun `a module with migrations and no pinned floor fails the snapshot check`() {
        val output: String = fixture.checkAndFail(
            task = ":core:database:$SNAPSHOT_TASK",
            modules = mapOf(":core:database" to module()),
            sources = mapOf(
                "$MIGRATION_DIRECTORY/0.sqm" to MIGRATION_SOURCE,
                "$SNAPSHOT_DIRECTORY/1.db" to SNAPSHOT_SOURCE,
            ),
        )

        assertTrue(output.contains("no pinned snapshot floor"), output)
    }

    @Test
    fun `a module that pins a floor and has no schema files fails the snapshot check`() {
        val output: String = fixture.checkAndFail(
            task = ":core:database:$SNAPSHOT_TASK",
            modules = mapOf(":core:database" to module(snapshotFloor = 3)),
        )

        assertTrue(output.contains(MISSING_SCHEMA), output)
    }

    @Test
    fun `a module that pins a floor over empty schema folders fails the snapshot check`() {
        File(temporaryFolder.root, SNAPSHOT_DIRECTORY).mkdirs()

        val output: String = fixture.checkAndFail(
            task = ":core:database:$SNAPSHOT_TASK",
            modules = mapOf(":core:database" to module(snapshotFloor = 3)),
        )

        assertTrue(output.contains(MISSING_SCHEMA), output)
    }

    @Test
    fun `a module without sqldelight passes the snapshot check`() {
        val result: BuildResult = fixture.check(
            task = ":core:database:$SNAPSHOT_TASK",
            modules = mapOf(":core:database" to module()),
        )

        assertSucceeded(result, ":core:database:$SNAPSHOT_TASK")
    }

    @Test
    fun `a key that passes a value class id fails the lazy key check`() {
        val output: String = fixture.checkAndFail(
            task = ":feature:loan:$LAZY_KEY_TASK",
            modules = mapOf(":feature:loan" to module()),
            sources = mapOf(
                "feature/loan/src/main/kotlin/LoanRowUi.kt" to TYPED_ID_MODEL,
                "feature/loan/src/main/kotlin/PersonLoansScreen.kt" to TYPED_ID_KEY,
            ),
        )

        assertTrue(output.contains("PersonLoansScreen.kt:3"), output)
    }

    @Test
    fun `a key that passes the underlying primitive passes the lazy key check`() {
        val result: BuildResult = fixture.check(
            task = ":feature:loan:$LAZY_KEY_TASK",
            modules = mapOf(":feature:loan" to module()),
            sources = mapOf(
                "feature/loan/src/main/kotlin/LoanRowUi.kt" to TYPED_ID_MODEL,
                "feature/loan/src/main/kotlin/PersonLoansScreen.kt" to UNDERLYING_VALUE_KEY,
            ),
        )

        assertSucceeded(result, ":feature:loan:$LAZY_KEY_TASK")
    }

    @Test
    fun `a key that passes an id this module declares as a String passes the lazy key check`() {
        val result: BuildResult = fixture.check(
            task = ":feature:loan:$LAZY_KEY_TASK",
            modules = mapOf(":feature:loan" to module()),
            sources = mapOf(
                "feature/loan/src/main/kotlin/LoanRowUi.kt" to PRIMITIVE_ID_MODEL,
                "feature/loan/src/main/kotlin/PersonLoansScreen.kt" to TYPED_ID_KEY,
            ),
        )

        assertSucceeded(result, ":feature:loan:$LAZY_KEY_TASK")
    }

    @Test
    fun `a callable reference to a value class id fails the lazy key check`() {
        val output: String = fixture.checkAndFail(
            task = ":feature:loan:$LAZY_KEY_TASK",
            modules = mapOf(":feature:loan" to module()),
            sources = mapOf(
                "feature/loan/src/main/kotlin/LoanRowUi.kt" to TYPED_ID_MODEL,
                "feature/loan/src/main/kotlin/PersonLoansScreen.kt" to TYPED_ID_REFERENCE_KEY,
            ),
        )

        assertTrue(output.contains("LoanRowUi.loanId is LoanId"), output)
    }

    @Test
    fun `a key whose property another module declares passes the lazy key check`() {
        val result: BuildResult = fixture.check(
            task = ":feature:loan:$LAZY_KEY_TASK",
            modules = mapOf(":feature:loan" to module()),
            sources = mapOf(
                "feature/loan/src/main/kotlin/PersonLoansScreen.kt" to FOREIGN_ID_KEY,
            ),
        )

        assertSucceeded(result, ":feature:loan:$LAZY_KEY_TASK")
    }

    @Test
    fun `a value class id shadowed by a same-named String elsewhere fails the lazy key check`() {
        val output: String = fixture.checkAndFail(
            task = ":feature:loan:$LAZY_KEY_TASK",
            modules = mapOf(":feature:loan" to module()),
            sources = mapOf(
                "feature/loan/src/main/kotlin/LoanRowUi.kt" to TYPED_ID_MODEL,
                "feature/loan/src/main/kotlin/LoanDetailRoute.kt" to PRIMITIVE_ID_ROUTE,
                "feature/loan/src/main/kotlin/PersonLoansUiState.kt" to ROW_COLLECTION_STATE,
                "feature/loan/src/main/kotlin/PersonLoansScreen.kt" to STATE_COLLECTION_KEY,
            ),
        )

        assertTrue(output.contains("LoanRowUi.loanId is LoanId"), output)
    }

    @Test
    fun `an owner-scoped String id passes the lazy key check while a same-named value class exists`() {
        val result: BuildResult = fixture.check(
            task = ":feature:loan:$LAZY_KEY_TASK",
            modules = mapOf(":feature:loan" to module()),
            sources = mapOf(
                "feature/loan/src/main/kotlin/LoanRowUi.kt" to PRIMITIVE_ID_MODEL,
                "feature/loan/src/main/kotlin/LoanCache.kt" to TYPED_ID_CACHE,
                "feature/loan/src/main/kotlin/PersonLoansUiState.kt" to ROW_COLLECTION_STATE,
                "feature/loan/src/main/kotlin/PersonLoansScreen.kt" to STATE_COLLECTION_KEY,
            ),
        )

        assertSucceeded(result, ":feature:loan:$LAZY_KEY_TASK")
    }

    @Test
    fun `a value class declared by the host and instrumented fixtures alone passes the lazy key check`() {
        val result: BuildResult = fixture.check(
            task = ":feature:loan:$LAZY_KEY_TASK",
            modules = mapOf(":feature:loan" to module()),
            sources = mapOf(
                "feature/loan/src/test/kotlin/LoanFixtures.kt" to TYPED_ID_FIXTURE,
                "feature/loan/src/androidTest/kotlin/LoanFixtures.kt" to TYPED_ID_FIXTURE,
                "feature/loan/src/main/kotlin/PersonLoansScreen.kt" to FIXTURE_NAMED_KEY,
            ),
        )

        assertSucceeded(result, ":feature:loan:$LAZY_KEY_TASK")
    }

    @Test
    fun `line comments alone on up to three consecutive lines pass the comment check`() {
        val source: String = "// one\n// two\n// three\nclass Loan {\n    // one\n\n    // two\n    // three\n    // four\n}\n"

        val result: BuildResult = fixture.check(
            task = ":feature:loan:$COMMENT_TASK",
            modules = mapOf(":feature:loan" to GATE_ONLY_MODULE),
            sources = mapOf(LOAN_SOURCE to source),
        )

        assertSucceeded(result, ":feature:loan:$COMMENT_TASK")
    }

    @Test
    fun `a fourth consecutive line comment fails the comment check at its own line`() {
        val source: String = "// one\n// two\n// three\n// four\nval loans: Int = 1\n"

        assertEquals(setOf(4), commentLines(source))
    }

    @Test
    fun `a line comment after code fails the comment check`() {
        val source: String = "// alone\nval loans: Int = 1 // trailing\nval people: Int = 2\n"

        assertEquals(setOf(2), commentLines(source))
    }

    @Test
    fun `a block comment and a KDoc fail the comment check at the line they open`() {
        val source: String = "/* block */\nval loans: Int = 1 /* trailing */\n/**\n * KDoc\n */\nclass Loan\n"

        assertEquals(setOf(1, 2, 3), commentLines(source))
    }

    @Test
    fun `a nested block comment ends with its outer delimiter`() {
        val source: String = "/* outer /* inner */\n// still inside\n*/\nval loans: Int = 1 // outside\n"

        assertEquals(setOf(1, 4), commentLines(source))
    }

    @Test
    fun `a comment in a test source set fails the comment check`() {
        val path: String = "feature/loan/src/test/kotlin/LoanTest.kt"

        assertEquals(setOf(1), commentLines(path = path, source = "class LoanTest // reason\n"))
    }

    @Test
    fun `a comment in the build script of a module fails the comment check`() {
        val output: String = fixture.checkAndFail(
            task = ":feature:loan:$COMMENT_TASK",
            modules = mapOf(":feature:loan" to "$GATE_ONLY_MODULE // reason"),
        )

        assertTrue(output.contains("feature/loan/build.gradle.kts:1"), output)
    }

    @Test
    fun `a comment in the root scripts or in build-logic fails the comment check of the root`() {
        val commented: List<String> = listOf(
            "init.gradle.kts",
            "build-logic/settings.gradle.kts",
            "build-logic/convention/build.gradle.kts",
            "build-logic/convention/src/main/kotlin/Convention.kt",
            "build-logic/convention/src/test/kotlin/ConventionTest.kt",
        )
        val generated: String = "build-logic/convention/build/generated/Accessors.kt"

        val output: String = fixture.checkAndFail(
            task = ":$COMMENT_TASK",
            modules = emptyMap(),
            sources = (commented + generated).associateWith { "/* reason */\n" } +
                ("build.gradle.kts" to GATE_ONLY_MODULE),
        )

        commented.forEach { path -> assertTrue(output.contains("$path:1"), "$path is not reported: $output") }
        assertFalse(output.contains(generated), output)
    }

    @Test
    fun `comment delimiters inside strings and templates pass the comment check`() {
        val source: String = "val url: String = \"https://sample.com/*\"\n" +
            "val raw: String = \"\"\"\n// raw\n/* raw */\n\"\"\"\n" +
            "val path: String = \"\${url}//\${url}/*\"\n"

        val result: BuildResult = fixture.check(
            task = ":feature:loan:$COMMENT_TASK",
            modules = mapOf(":feature:loan" to GATE_ONLY_MODULE),
            sources = mapOf(LOAN_SOURCE to source),
        )

        assertSucceeded(result, ":feature:loan:$COMMENT_TASK")
    }

    @Test
    fun `an escaped quote does not end a string`() {
        val source: String = "val url: String = \"\\\" // \\\\\"\nval loans: Int = 1 // reason\n"

        assertEquals(setOf(2), commentLines(source))
    }

    @Test
    fun `a raw string that ends in extra quotes ends at the last one`() {
        val source: String = "val raw: String = \"\"\"a \"b\" // \\\"\"\"\"\"\nval loans: Int = 1 // reason\n"

        assertEquals(setOf(2), commentLines(source))
    }

    @Test
    fun `a string nested in a template keeps its delimiters`() {
        val source: String = "val url: String = \"\${names.map { \"{ // \${it}\" }} // \"\n" +
            "val raw: String = \"\"\"\${\"\"\" // \"\"\"} // \"\"\"\n" +
            "val loans: Int = 1 // reason\n"

        assertEquals(setOf(3), commentLines(source))
    }

    @Test
    fun `a comment inside a template fails the comment check`() {
        val source: String = "val total: String = \"\${loans /* reason */}\"\n" +
            "val raw: String = \"\"\"\n\${\n    loans // reason\n}\"\"\"\n"

        assertEquals(setOf(1, 4), commentLines(source))
    }

    @Test
    fun `a multi-dollar string opens a template only at its own dollar count`() {
        val source: String = "val schema: String = \$\$\"\"\"\${ // \$\${loans /* reason */} // \"\"\"\n" +
            "val loans: Int = 1 // reason\n"

        assertEquals(setOf(1, 2), commentLines(source))
    }

    @Test
    fun `a quote or a slash in a char literal opens nothing`() {
        val source: String = "val marks: List<Char> = listOf('\"', '/', '\\'', '\\\\', '\"')\n" +
            "val url: String = \"//\"\n" +
            "val loans: Int = 1 // reason\n"

        assertEquals(setOf(3), commentLines(source))
    }

    @Test
    fun `a backtick identifier keeps its delimiters`() {
        val source: String = "fun `reads https://sample and a \" mark`(): Int = 1\nval loans: Int = 1 // reason\n"

        assertEquals(setOf(2), commentLines(source))
    }

    private fun commentLines(source: String): Set<Int> = commentLines(path = LOAN_SOURCE, source = source)

    private fun commentLines(path: String, source: String): Set<Int> {
        val output: String = fixture.checkAndFail(
            task = ":feature:loan:$COMMENT_TASK",
            modules = mapOf(":feature:loan" to GATE_ONLY_MODULE),
            sources = mapOf(path to source),
        )
        return Regex("""${Regex.escape(path)}:(\d+)""").findAll(output).map { it.groupValues[1].toInt() }.toSet()
    }

    private fun assertSucceeded(result: BuildResult, taskPath: String) {
        assertEquals(TaskOutcome.SUCCESS, result.task(taskPath)?.outcome, taskPath)
    }

    private fun module(
        vararg dependencies: String,
        testDependencies: Array<String> = emptyArray(),
        instrumentedTestDependencies: Array<String> = emptyArray(),
        snapshotFloor: Int? = null,
    ): String = buildString {
        appendLine("""plugins { id("justchill.android.library") }""")
        if (snapshotFloor != null) {
            appendLine("sqlDelightSnapshots { floor.set($snapshotFloor) }")
        }
        appendLine("dependencies {")
        dependencies.forEach { appendLine("""    implementation(project("$it"))""") }
        testDependencies.forEach { appendLine("""    testImplementation(project("$it"))""") }
        instrumentedTestDependencies.forEach { appendLine("""    androidTestImplementation(project("$it"))""") }
        appendLine("}")
    }

    private fun jvmModule(vararg dependencies: String): String = buildString {
        appendLine("""plugins { id("justchill.jvm.library") }""")
        appendLine("dependencies {")
        dependencies.forEach { appendLine("""    implementation(project("$it"))""") }
        appendLine("}")
    }

    private companion object {
        const val COMPOSE_VIEW_MODEL_SOURCE: String =
            "package sample\n\nimport androidx.compose.runtime.Immutable\n\n@Immutable\nclass LoanViewModel\n"

        const val BOUNDARY_TASK: String = QualityGateConventionPlugin.BOUNDARY_TASK
        const val COMPOSE_TASK: String = QualityGateConventionPlugin.COMPOSE_TASK
        const val SNAPSHOT_TASK: String = QualityGateConventionPlugin.SNAPSHOT_TASK

        const val LAZY_KEY_TASK: String = QualityGateConventionPlugin.LAZY_KEY_TASK

        const val COMMENT_TASK: String = QualityGateConventionPlugin.COMMENT_TASK
        const val GATE_ONLY_MODULE: String = """plugins { id("justchill.quality.gate") }"""
        const val LOAN_SOURCE: String = "feature/loan/src/main/kotlin/Loan.kt"

        const val TYPED_ID_MODEL: String =
            "package sample\n\ndata class LoanRowUi(\n    val loanId: LoanId,\n)\n"
        const val TYPED_ID_KEY: String =
            "package sample\n\nfun rows() = items(loans, key = { it.loanId }) { }\n"
        const val UNDERLYING_VALUE_KEY: String =
            "package sample\n\nfun rows() = items(loans, key = { it.loanId.value }) { }\n"
        const val PRIMITIVE_ID_MODEL: String =
            "package sample\n\ndata class LoanRowUi(\n    val loanId: String,\n)\n"
        const val TYPED_ID_REFERENCE_KEY: String =
            "package sample\n\nfun rows() = items(loans, key = LoanRowUi::loanId) { }\n"
        const val PRIMITIVE_ID_ROUTE: String =
            "package sample\n\ndata class LoanDetailRoute(val loanId: String)\n"
        const val ROW_COLLECTION_STATE: String =
            "package sample\n\ndata class PersonLoansUiState(\n    val loans: List<LoanRowUi>,\n)\n"
        const val STATE_COLLECTION_KEY: String =
            "package sample\n\nfun rows() = items(state.loans, key = { it.loanId }) { }\n"

        const val TYPED_ID_CACHE: String =
            "package sample\n\ndata class LoanCache(\n    val loanId: LoanId,\n)\n"
        const val TYPED_ID_FIXTURE: String =
            "package sample\n\ndata class LoanFixture(\n    val fixtureId: LoanId,\n)\n"
        const val FIXTURE_NAMED_KEY: String =
            "package sample\n\nfun rows() = items(loans, key = { it.fixtureId }) { }\n"

        const val FOREIGN_ID_KEY: String =
            "package sample\n\nfun rows() = items(loans, key = { it.pendingId }) { }\n"

        const val COMPOSE_SOURCE: String = "package sample\n\nimport androidx.compose.runtime.Immutable\n"
        const val MIGRATION_DIRECTORY: String = "core/database/src/main/sqldelight/com/sample"
        const val SNAPSHOT_DIRECTORY: String = "core/database/src/main/sqldelight/databases"
        const val MIGRATION_SOURCE: String = "ALTER TABLE sample ADD COLUMN note TEXT;\n"
        const val SNAPSHOT_SOURCE: String = "SQLite format 3\n"
        const val MISSING_SCHEMA: String =
            ":core:database pins the snapshot floor 3.db but has no migration under src/main/sqldelight " +
                "and no snapshot under src/main/sqldelight/databases"
    }
}
