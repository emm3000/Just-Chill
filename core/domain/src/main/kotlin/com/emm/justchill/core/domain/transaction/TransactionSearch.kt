package com.emm.justchill.core.domain.transaction

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.SearchTerm

class TransactionSearch(query: String) {

    private val searchedAmount: Money? = parseAmountQuery(query)
    private val noteTerms: List<SearchTerm> = noteSpellings(query).map(::SearchTerm)

    fun matches(description: String, amount: Money): Boolean =
        amount == searchedAmount || noteTerms.any { term: SearchTerm -> term.isFoundIn(description) }

    private fun noteSpellings(query: String): Set<String> =
        if (searchedAmount == null) setOf(query) else setOf(query, query.withoutAmountMarks())
}
