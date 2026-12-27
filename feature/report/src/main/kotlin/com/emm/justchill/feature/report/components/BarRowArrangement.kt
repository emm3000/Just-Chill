package com.emm.justchill.feature.report.components

internal enum class BarRowArrangement {
    OneLine,
    BarBelow,
    FiguresBelow,
}

internal fun barRowArrangement(
    width: Int,
    widestName: Int,
    figuresWidth: Int,
    gap: Int,
    shortestBar: Int,
): BarRowArrangement {
    val besideFigures: Int = width - figuresWidth - gap
    return when {
        widestName + gap + shortestBar <= besideFigures -> BarRowArrangement.OneLine
        widestName <= besideFigures -> BarRowArrangement.BarBelow
        else -> BarRowArrangement.FiguresBelow
    }
}
