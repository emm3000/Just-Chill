package com.emm.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

@DisableCachingByDefault(because = "Writing one small file is cheaper than a build cache round trip")
abstract class GenerateBuildInfoTask : DefaultTask() {

    @get:Input
    abstract val commitHash: Property<String>

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun generate() {
        val full = normalizeCommitHash(commitHash.get())

        val packageDir = outputDirectory.get().asFile.resolve("com/emm/justchill")
        packageDir.mkdirs()
        packageDir.resolve("BuildInfo.kt").writeText(
            """
            |package com.emm.justchill
            |
            |// Not `const val`: a const is inlined into its readers, so every commit would recompile them.
            |object BuildInfo {
            |    val commitHash: String = "$full"
            |}
            |
            """.trimMargin(),
        )
    }

    internal companion object {
        const val UNKNOWN_COMMIT = "unknown"

        private val FULL_SHA = Regex("[0-9a-f]{40}")

        fun normalizeCommitHash(raw: String): String {
            val trimmed = raw.trim().lowercase()
            return if (FULL_SHA.matches(trimmed)) trimmed else UNKNOWN_COMMIT
        }
    }
}
