package com.emm.buildlogic.internal

import org.gradle.api.Project
import org.gradle.process.ExecOutput

private const val GIT_VARIABLE_PREFIX: String = "GIT_"
private const val SUCCESS_EXIT_VALUE: Int = 0

// Resolved while configuring, so it is a configuration-cache input and a new commit or tag invalidates the entry.
internal fun Project.gitOutput(vararg arguments: String): String? {
    val output: ExecOutput = providers.exec {
        commandLine(listOf("git") + arguments)
        setEnvironment(environment.filterKeys { !it.startsWith(GIT_VARIABLE_PREFIX) })
        // A failed exec fails the configuration cache even when caught, so the exit value is read instead.
        isIgnoreExitValue = true
    }
    val standardOutput: String = output.standardOutput.asText.get().trim()
    return standardOutput.takeIf { output.result.get().exitValue == SUCCESS_EXIT_VALUE }
}
