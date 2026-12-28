package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.format.SpanishDateFormat
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral
import kotlinx.datetime.LocalDate

internal fun Money.inSoles(): String = formatNeutral(format())

internal fun YearMonth.inSentence(): String = SpanishDateFormat.fullMonth(month)

internal fun LocalDate.dayOfMonth(): String = "$day de ${SpanishDateFormat.fullMonth(month)}"

internal fun Money.asDifferenceWith(reference: String, same: String = "Lo mismo"): String = when {
    cents < 0L -> "${(-this).inSoles()} menos que $reference"
    cents > 0L -> "${inSoles()} más que $reference"
    else -> "$same que $reference"
}
