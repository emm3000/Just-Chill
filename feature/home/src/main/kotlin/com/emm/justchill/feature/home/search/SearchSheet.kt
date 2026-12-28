package com.emm.justchill.feature.home.search

sealed interface SearchSheet {

    data object Categories : SearchSheet

    data class Amounts(val range: TypedAmountRange) : SearchSheet
}
