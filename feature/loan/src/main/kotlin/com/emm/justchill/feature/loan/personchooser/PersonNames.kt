package com.emm.justchill.feature.loan.personchooser

import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.personKey

internal fun List<DirectedPersonBalance>.namesWithTheirsFirst(direction: LoanDirection): List<String> =
    sortedBy { it.direction != direction }.map(DirectedPersonBalance::personName).distinctBy(::personKey)

internal fun List<String>.namedLike(typed: String): List<String> =
    filter { name: String -> personKey(typed) in personKey(name) }

internal fun List<String>.spellingOf(typed: String): String =
    find { name: String -> personKey(name) == personKey(typed) } ?: typed.trim()
