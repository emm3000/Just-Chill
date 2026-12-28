package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.format.NumberFormatEs
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.core.presentation.format.monthLabel

private const val CENTS_PER_SOL: Long = 100L

private val countWords: List<String> = listOf("cero", "un", "dos", "tres", "cuatro", "cinco", "seis")

internal fun lastMonthsTitle(count: Int, shownMonth: YearMonth, timing: MonthTiming): String =
    if (timing == MonthTiming.Current) {
        "Tus últimos ${countWords[count]} meses"
    } else {
        "Los ${countWords[count]} meses hasta ${shownMonth.nameInSentence}"
    }

internal val List<MonthSpendUi>.limitText: String?
    get() {
        val limits: List<Money> = mapNotNull(MonthSpendUi::limit).distinct()
        val shownMonth: MonthSpendUi = last()
        return when {
            limits.isEmpty() -> null
            shownMonth.limit == null -> "Límite en puntos"
            limits.size == 1 -> "Límite ${shownMonth.limit.wholeSolesFormatted()}"
            else -> "Límite de ${shownMonth.month.nameInSentence} ${shownMonth.limit.wholeSolesFormatted()}"
        }
    }

internal val MonthSpendUi.spokenText: String
    get() = listOfNotNull(
        "${month.monthLabel()}: gastaste ${spend.unsignedFormatted()}",
        limit?.let { ownLimit: Money -> "límite ${ownLimit.wholeSolesFormatted()}" },
    ).joinToString(separator = ", ")

internal val MonthSpendUi.sharedText: String
    get() {
        val spendText: String = "${month.monthLabel()}: ${spend.unsignedFormatted()}"
        return if (limit == null) spendText else "$spendText (límite ${limit.wholeSolesFormatted()})"
    }

private fun Money.wholeSolesFormatted(): String = formatNeutral(NumberFormatEs.integer(cents / CENTS_PER_SOL))
