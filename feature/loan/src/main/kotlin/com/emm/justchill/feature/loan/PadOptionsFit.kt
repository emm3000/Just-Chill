package com.emm.justchill.feature.loan

internal data class PadOptionsFit(val widths: List<Int>, val hasDrawings: Boolean, val linesOfLabel: Int = 1) {

    fun isWithin(room: Int): Boolean = widths.sum() <= room

    fun withNoteOf(noteWidth: Int, noteIndex: Int): PadOptionsFit = copy(
        widths = widths.mapIndexed { index: Int, width: Int ->
            if (index == noteIndex) minOf(noteWidth, width) else width
        },
    )

    fun narrowedAroundTheNote(room: Int, noteIndex: Int): PadOptionsFit {
        val noteWidth: Int = widths[noteIndex]
        val othersWidth: Int = widths.sum() - noteWidth
        val othersRoom: Int = minOf(room - noteWidth, othersWidth)
        return copy(
            widths = widths.mapIndexed { index: Int, width: Int ->
                if (index == noteIndex) width else width * othersRoom / othersWidth
            },
        )
    }
}

internal class PadOptionsRoom(private val room: Int, private val noteIndex: Int, private val shortestNote: Int) {

    fun fit(drawn: PadOptionsFit, plain: PadOptionsFit, folded: PadOptionsFit): PadOptionsFit {
        val noteRoom: Int = room - plain.widths.sum() + plain.widths[noteIndex]
        return when {
            drawn.isWithin(room) -> drawn
            noteRoom >= shortestNote -> plain.withNoteOf(noteRoom, noteIndex)
            else -> folded.withNoteOf(shortestNote, noteIndex).narrowedAroundTheNote(room, noteIndex)
        }
    }
}
