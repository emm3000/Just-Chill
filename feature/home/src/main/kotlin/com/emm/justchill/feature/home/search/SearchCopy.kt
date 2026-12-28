package com.emm.justchill.feature.home.search

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.SEARCH_RESULT_LIMIT
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatIncome
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.feature.home.ReadFailure
import com.emm.justchill.feature.home.pageTitle
import kotlinx.datetime.LocalDate

internal const val NEWEST_ONLY: String = "Solo cuenta los $SEARCH_RESULT_LIMIT movimientos más recientes."

private const val NO_CENTS: String = ".00"

internal val FoundTotals.countText: String
    get() = movementCountText(count)

internal val FoundTotals.spokenText: String
    get() = listOfNotNull(
        countText,
        spend?.let { amount: Money -> "gastaste ${formatNeutral(amount.format())}" },
        income?.let { amount: Money -> "entró ${formatNeutral(amount.format())}" },
    ).joinToString()

internal val FoundTotals.monthTotal: String?
    get() = spend?.let { amount: Money -> formatNeutral(amount.format()) }
        ?: income?.let { amount: Money -> formatIncome(amount.format()) }

internal val FoundTotals.spokenMonthTotal: String?
    get() = spend?.let { amount: Money -> "gastaste ${formatNeutral(amount.format())}" }
        ?: income?.let { amount: Money -> "entró ${formatNeutral(amount.format())}" }

internal fun foundMonthTitle(
    month: YearMonth,
    currentMonth: YearMonth,
    count: Int,
    firstDayCounted: LocalDate?,
): String {
    val counted: String = "${month.pageTitle(currentMonth)}, ${movementCountText(count)}"
    return if (firstDayCounted == null) counted else "$counted desde el ${firstDayCounted.day}"
}

internal fun categoriesChipLabel(chosen: List<SelectableCategory>): String = when (chosen.size) {
    0 -> "Categoría"
    1 -> chosen.single().name
    else -> "${chosen.size} categorías"
}

internal fun TransactionFilter.amountsChipLabel(): String {
    val from: String? = minAmount?.endText()
    val to: String? = maxAmount?.endText()
    return when {
        from == null && to == null -> "Monto"
        from == null -> "Hasta $to"
        to == null -> "Desde $from"
        from == to -> from
        else -> "$from a $to"
    }
}

internal val TransactionFilter.hasAmounts: Boolean
    get() = minAmount != null || maxAmount != null

internal fun nothingFoundPage(
    asked: TransactionFilter,
    chosen: List<SelectableCategory>,
    failure: ReadFailure?,
): SearchPage.NothingFound = SearchPage.NothingFound(
    title = listOfNotNull(
        "Nada",
        asked.query.takeIf(String::isNotEmpty)?.let { query: String -> "con «$query»" },
        chosen.takeIf { it.isNotEmpty() }?.let { categories -> "en ${categoriesChipLabel(categories)}" },
        asked.amountsInASentence(),
    ).joinToString(" "),
    hint = asked.whatElseToTry(),
    clearLabel = when {
        asked.hasAmounts && asked.categoryIds.isNotEmpty() -> "Quitar los filtros"
        asked.hasAmounts || asked.categoryIds.isNotEmpty() -> "Quitar el filtro"
        else -> null
    },
    failure = failure,
)

private fun TransactionFilter.amountsInASentence(): String? {
    val from: String? = minAmount?.endText()
    val to: String? = maxAmount?.endText()
    return when {
        from == null && to == null -> null
        from == null -> "hasta $to"
        to == null -> "desde $from"
        from == to -> "de $from"
        else -> "entre $from y $to"
    }
}

private fun TransactionFilter.whatElseToTry(): String {
    val wider: String = listOfNotNull(
        "todas las categorías".takeIf { categoryIds.isNotEmpty() },
        "todos los montos".takeIf { hasAmounts },
    ).joinToString(" y ")
    return when {
        wider.isEmpty() -> "Prueba con otra palabra o con el monto exacto."
        query.isEmpty() -> "Busca en $wider."
        else -> "Prueba con otra palabra o busca en $wider."
    }
}

private fun Money.endText(): String = formatNeutral(format().removeSuffix(NO_CENTS))

private fun movementCountText(count: Int): String = if (count == 1) "1 movimiento" else "$count movimientos"
