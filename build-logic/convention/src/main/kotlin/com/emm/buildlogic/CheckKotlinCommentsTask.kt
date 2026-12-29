package com.emm.buildlogic

import com.emm.buildlogic.internal.KotlinCommentFinder
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.IgnoreEmptyDirectories
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.File

abstract class CheckKotlinCommentsTask : DefaultTask() {

    @get:InputFiles
    @get:IgnoreEmptyDirectories
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: ConfigurableFileCollection

    @get:OutputFile
    abstract val report: RegularFileProperty

    @TaskAction
    fun check() {
        val files: List<File> = sources.files.filter { it.isFile }.sorted()
        val offenders: List<String> = files.flatMap(::refusedSites)

        if (offenders.isNotEmpty()) {
            throw GradleException(offenders.joinToString(separator = "\n", prefix = "$FAILURE_HEADER\n"))
        }

        val reportFile: File = report.get().asFile
        reportFile.parentFile.mkdirs()
        reportFile.writeText("files=${files.size}")
    }

    private fun refusedSites(file: File): List<String> =
        KotlinCommentFinder(file.readText()).refusedLines().map { line -> "${file.invariantSeparatorsPath}:$line" }

    private companion object {
        const val FAILURE_HEADER: String =
            "A Kotlin comment is a // alone on its line, three consecutive lines at most. " +
                "See .claude/rules/kotlin-style.md, Comments:"
    }
}
