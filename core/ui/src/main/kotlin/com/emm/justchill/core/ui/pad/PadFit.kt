package com.emm.justchill.core.ui.pad

import com.emm.justchill.core.ui.chips.ChipGridFit

data class PadFit<Chip>(val grid: ChipGridFit<Chip>, val gap: Int, val amountMaxHeight: Int, val gridHeight: Int)
