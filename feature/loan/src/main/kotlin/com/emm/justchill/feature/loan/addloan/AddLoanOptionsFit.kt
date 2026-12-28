package com.emm.justchill.feature.loan.addloan

internal data class AddLoanOptionsFit(val day: Int, val note: Int, val interest: Int, val hasDrawings: Boolean) {

    fun isWithin(room: Int): Boolean = day + note + interest <= room
}

internal fun fitAddLoanOptions(
    room: Int,
    drawn: AddLoanOptionsFit,
    plain: AddLoanOptionsFit,
    shortestNote: Int,
): AddLoanOptionsFit = when {
    drawn.isWithin(room) -> drawn
    plain.isWithin(room) -> plain
    else -> plain.copy(note = (room - plain.day - plain.interest).coerceAtLeast(minOf(shortestNote, plain.note)))
}
