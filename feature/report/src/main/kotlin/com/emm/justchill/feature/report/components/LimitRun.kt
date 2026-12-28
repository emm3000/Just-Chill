package com.emm.justchill.feature.report.components

internal data class LimitRun(val firstBar: Int, val lastBar: Int, val fraction: Float)

internal fun limitRuns(bars: List<MonthBar>): List<LimitRun> =
    bars.foldIndexed(emptyList()) { index: Int, runs: List<LimitRun>, bar: MonthBar ->
        val previous: LimitRun? = runs.lastOrNull()
        when {
            bar.limitFraction == null -> runs

            previous?.lastBar == index - 1 && previous.fraction == bar.limitFraction ->
                runs.dropLast(1) + previous.copy(lastBar = index)

            else -> runs + LimitRun(firstBar = index, lastBar = index, fraction = bar.limitFraction)
        }
    }
