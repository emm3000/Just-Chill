package com.emm.justchill.feature.account

internal enum class AmountPlacement { BesideTitle, LastLine }

internal fun amountPlacement(titleWidth: Int, amountWidth: Int, gap: Int, room: Int): AmountPlacement =
    if (titleWidth + gap + amountWidth <= room) AmountPlacement.BesideTitle else AmountPlacement.LastLine
