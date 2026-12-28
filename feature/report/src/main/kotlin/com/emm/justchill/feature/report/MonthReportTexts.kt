package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.format.CURRENCY_PREFIX
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.core.presentation.format.monthLabel
import com.emm.justchill.core.presentation.format.monthYearLabel
import kotlin.math.abs

private const val HUNDRED: Long = 100L

private val countWords: List<String> = listOf("cero", "un", "dos", "tres", "cuatro", "cinco", "seis")

internal fun reportTitle(month: YearMonth, currentMonth: YearMonth): String =
    if (month.year == currentMonth.year) month.monthLabel() else month.monthYearLabel()

internal val YearMonth.nameInSentence: String
    get() = monthLabel().lowercase()

internal fun Money.unsignedFormatted(): String = formatNeutral(format())

internal val MonthReportUi.spendLabel: String
    get() = if (timing == MonthTiming.Current) "Gastaste" else "Gastaste en ${month.nameInSentence}"

internal val MonthReportUi.differenceText: String?
    get() {
        val difference: Money = differenceWithMonthBefore ?: return null
        val amount: String = Money(abs(difference.cents)).unsignedFormatted()
        val reference: String =
            if (timing == MonthTiming.Current) "hace un mes" else "en ${month.previous().nameInSentence}"
        return when {
            difference.cents > 0L -> "$amount más que $reference"
            difference.cents < 0L -> "$amount menos que $reference"
            else -> "Lo mismo que $reference"
        }
    }

internal val MonthReportUi.closingText: String?
    get() {
        if (timing != MonthTiming.Closed || income.cents == 0L) return null
        return when {
            spend.cents > income.cents -> "Gastaste ${(spend - income).unsignedFormatted()} más de lo que entró."
            spend == income -> "Gastaste todo lo que entró."
            else -> ofEachHundredText()
        }
    }

private fun MonthReportUi.ofEachHundredText(): String {
    val rounded: Long = (spend.cents * HUNDRED + income.cents / 2) / income.cents
    val leastSpent: Long = if (spend.cents == 0L) 0L else 1L
    val spent: Long = rounded.coerceIn(leastSpent, HUNDRED - 1)
    return "De cada $CURRENCY_PREFIX$HUNDRED que entraron, gastaste $CURRENCY_PREFIX$spent " +
        "y te quedaron $CURRENCY_PREFIX${HUNDRED - spent}."
}

internal val MonthReportUi.emptyMonthTitle: String
    get() = when (timing) {
        MonthTiming.Current -> "Aún no hay nada en ${month.nameInSentence}"
        MonthTiming.Closed, MonthTiming.Ahead -> "No anotaste nada en ${month.nameInSentence}"
    }

internal val MonthReportUi.emptyMonthHint: String
    get() = when (timing) {
        MonthTiming.Current -> "Con tu primer gasto del mes verás aquí en qué se va tu plata."
        MonthTiming.Closed, MonthTiming.Ahead -> "Elige otro mes para ver en qué se fue tu plata."
    }

internal val MonthReportUi.lastMonthsTitle: String
    get() {
        val count: String = countWords[comparedMonths.size]
        return if (timing == MonthTiming.Current) {
            "Tus últimos $count meses"
        } else {
            "Los $count meses hasta ${month.nameInSentence}"
        }
    }
