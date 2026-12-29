package com.emm.justchill.core.presentation.note

const val MAX_NOTE_CHARS: Int = 120

fun canChangeNote(from: String, to: String): Boolean = to.length <= MAX_NOTE_CHARS || to.length <= from.length

fun noteAfterClosing(note: String, shownText: String): String {
    val isKept: Boolean = shownText == note || !canChangeNote(from = note, to = shownText)
    return if (isKept) note else shownText.trim()
}
