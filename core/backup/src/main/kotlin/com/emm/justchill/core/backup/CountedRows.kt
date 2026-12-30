package com.emm.justchill.core.backup

import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

private val COUNTED_SECTIONS: List<String> =
    listOf("categories", "transactions", "loans", "loanPayments", "monthlyLimits")

internal fun JsonObject.countedRows(): Int = COUNTED_SECTIONS.sumOf { section: String ->
    (this[section] as? JsonArray).orEmpty().size
}

internal fun LocalSnapshot.countedRows(): Int =
    categories.size + transactions.size + loans.size + loanPayments.size + monthlyLimits.orEmpty().size
