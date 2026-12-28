package com.emm.justchill.feature.loan

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.shared.LoanId
import kotlinx.datetime.LocalDate

private const val LONGEST_NOTE_IN_LABEL: Int = 40

private val whitespaceRun: Regex = Regex("\\s+")

internal fun Loan.noteOnOneLine(): String = note.trim().replace(whitespaceRun, " ")

internal fun List<Loan>.labels(today: LocalDate): Map<LoanId, String> {
    val loansPerNote: Map<String, Int> = groupingBy { loan -> loan.shortNote() }.eachCount()
    return associate { loan: Loan -> loan.id to loan.label(loansPerNote.getValue(loan.shortNote()), today) }
}

internal fun Loan.nameInSentence(today: LocalDate): String =
    shortNote().ifEmpty { "la deuda del ${shortDay(lentAt.date, today)}" }

private fun Loan.label(loansWithSameNote: Int, today: LocalDate): String {
    val day: String = shortDay(lentAt.date, today)
    val shortNote: String = shortNote()
    return when {
        shortNote.isEmpty() -> "Deuda del $day"
        loansWithSameNote > 1 -> "$shortNote del $day"
        else -> shortNote
    }
}

private fun Loan.shortNote(): String {
    val note: String = noteOnOneLine()
    return if (note.length <= LONGEST_NOTE_IN_LABEL) note else "${note.take(LONGEST_NOTE_IN_LABEL).trimEnd()}…"
}
