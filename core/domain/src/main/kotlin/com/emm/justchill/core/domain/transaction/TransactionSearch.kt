package com.emm.justchill.core.domain.transaction

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.SearchTerm

class TransactionSearch(query: String) {

    private val searchedAmount: Money? = parseAmountQuery(query)
    private val terms: List<SearchTerm> = spellings(query).map(::SearchTerm)

    fun matches(description: String, amount: Money, categoryName: String?): Boolean = amount == searchedAmount ||
        terms.any { term: SearchTerm -> term.isFoundIn(description) || term.isFoundIn(categoryName.orEmpty()) }

    private fun spellings(query: String): Set<String> =
        if (searchedAmount == null) setOf(query) else setOf(query, query.withoutAmountMarks())
}
