package com.emm.justchill.feature.profile.phrase

import com.emm.justchill.core.presentation.format.NumberFormatEs

internal class CountedThing(val singular: String, val plural: String)

internal val MOVEMENTS: CountedThing = CountedThing("movimiento", "movimientos")
internal val DEBTS: CountedThing = CountedThing("deuda", "deudas")

internal fun CountedThing.named(count: Int): String = if (count == 1) singular else plural

internal fun countClause(count: Int, singular: String, plural: String): String =
    countClause(count, CountedThing(singular, plural))

internal fun countClause(count: Int, thing: CountedThing): String =
    "${NumberFormatEs.integer(count.toLong())} ${thing.named(count)}"

internal fun countClauses(vararg counts: Pair<Int, CountedThing>): List<String> =
    counts.filter { (count: Int, _: CountedThing) -> count > 0 }
        .map { (count: Int, thing: CountedThing) -> countClause(count, thing) }

internal fun joinedClauses(clauses: List<String>): String =
    if (clauses.size <= 1) clauses.joinToString() else "${clauses.dropLast(1).joinToString(", ")} y ${clauses.last()}"
