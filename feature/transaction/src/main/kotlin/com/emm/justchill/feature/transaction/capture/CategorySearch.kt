package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.shared.SearchTerm
import com.emm.justchill.core.presentation.category.SelectableCategory

internal fun List<SelectableCategory>.matching(query: String): List<SelectableCategory> {
    val term = SearchTerm(query)
    return filter { category: SelectableCategory -> term.isFoundIn(category.name) }
}
