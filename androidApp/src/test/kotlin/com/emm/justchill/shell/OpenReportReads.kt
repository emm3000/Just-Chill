package com.emm.justchill.shell

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

private const val SIX_MONTHS_BACK_FROM_AUGUST: String = "2026-03-01"

internal class OpenReportReads {

    private val open: MutableStateFlow<Int> = MutableStateFlow(0)

    val count: Int
        get() = open.value

    fun opened(startInclusive: String) {
        if (startInclusive == SIX_MONTHS_BACK_FROM_AUGUST) open.update { it + 1 }
    }

    fun closed(startInclusive: String) {
        if (startInclusive == SIX_MONTHS_BACK_FROM_AUGUST) open.update { it - 1 }
    }
}
