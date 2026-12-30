package com.emm.drivetry

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.Json

class Journal(private val folder: File, private val processId: String) {

    private val saved: MutableStateFlow<List<Try>> = MutableStateFlow(readAll())
    val tries: StateFlow<List<Try>> = saved

    @Synchronized
    fun start(attempt: Try) {
        write(attempt)
        saved.value = listOf(attempt) + saved.value
    }

    @Synchronized
    fun update(id: String, change: (Try) -> Try) {
        saved.value = saved.value.map { if (it.id == id) change(it).also(::write) else it }
    }

    fun closeCutTries(deathOf: (Try) -> String) {
        tries.value
            .filter { it.outcome(processId) == Outcome.CUT && it.endedAt == null && it.death == null }
            .forEach { cut -> update(cut.id) { it.copy(death = deathOf(it)) } }
    }

    private fun write(attempt: Try) {
        folder.mkdirs()
        val half = File(folder, "${attempt.id}.half")
        half.writeText(Json.encodeToString(attempt))
        Files.move(half.toPath(), fileOf(attempt).toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }

    private fun fileOf(attempt: Try): File = File(folder, "${attempt.id}.json")

    private fun readAll(): List<Try> = folder.listFiles { file -> file.extension == "json" }
        .orEmpty()
        .map { Json.decodeFromString<Try>(it.readText()) }
        .sortedByDescending(Try::startedAt)
}
