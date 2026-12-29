package com.emm.justchill.feature.home.search

sealed interface SearchPage {

    data object NothingAsked : SearchPage

    data object Loading : SearchPage

    data object Unreadable : SearchPage

    data class NothingFound(
        val title: String,
        val hint: String,
        val clearLabel: String?,
        val hasFailedRead: Boolean,
    ) : SearchPage

    data class Found(val results: SearchResults, val hasFailedRead: Boolean) : SearchPage
}
