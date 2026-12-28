package com.emm.justchill.feature.home.search

import com.emm.justchill.feature.home.ReadFailure

sealed interface SearchPage {

    data object NothingAsked : SearchPage

    data object Reading : SearchPage

    data class Unreadable(val failure: ReadFailure) : SearchPage

    data class NothingFound(val title: String, val hint: String, val clearLabel: String?, val failure: ReadFailure?) :
        SearchPage

    data class Found(val results: SearchResults, val failure: ReadFailure?) : SearchPage
}
