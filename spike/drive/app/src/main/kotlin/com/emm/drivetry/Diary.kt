package com.emm.drivetry

import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
enum class EventKind {
    CONNECTED,
    TOKEN_WITH_APP_OPEN,
    ACCESS_LOST,
    BACKGROUND_COPY,
    LISTED,
    READ_OWN,
    READ_FROM_REINSTALL,
    READ_FROM_OTHER_PHONE,
    DELETED,
    PROBLEM,
}

@Serializable
data class Event(val at: Long, val kind: EventKind, val detail: String)

class Diary(private val file: File) {

    private val saved: MutableStateFlow<List<Event>> = MutableStateFlow(readAll())
    val events: StateFlow<List<Event>> = saved

    @Synchronized
    fun add(kind: EventKind, detail: String) {
        val event = Event(at = System.currentTimeMillis(), kind = kind, detail = detail)
        file.appendText(Json.encodeToString(event) + "\n")
        saved.value += event
    }

    private fun readAll(): List<Event> =
        if (file.exists()) file.readLines().map { Json.decodeFromString<Event>(it) } else emptyList()
}
