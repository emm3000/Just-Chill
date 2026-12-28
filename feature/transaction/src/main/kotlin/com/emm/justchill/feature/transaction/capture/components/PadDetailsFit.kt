package com.emm.justchill.feature.transaction.capture.components

internal data class PadDetailsFit(val account: Int, val day: Int, val note: Int, val hasDrawings: Boolean) {

    fun isWithin(room: Int): Boolean = account + day + note <= room
}

internal fun fitPadDetails(room: Int, drawn: PadDetailsFit, plain: PadDetailsFit, shortestNote: Int): PadDetailsFit =
    when {
        drawn.isWithin(room) -> drawn
        plain.isWithin(room) -> plain
        else -> plain.cutTo(room, shortestNote)
    }

private fun PadDetailsFit.cutTo(room: Int, shortestNote: Int): PadDetailsFit {
    val cutNote: Int = (room - account - day).coerceAtLeast(minOf(shortestNote, note))
    val cutAccount: Int = (room - day - cutNote).coerceIn(0, account)
    return copy(account = cutAccount, note = cutNote)
}
