package com.emm.justchill.feature.account

internal enum class AmountPlacement { BesideTitle, LastLine }

internal fun amountPlacement(
    titleWidth: Int,
    amountWidth: Int,
    gap: Int,
    room: Int,
    isMetaWhole: Boolean,
): AmountPlacement {
    val isTitleWhole: Boolean = titleWidth + gap + amountWidth <= room
    return if (isTitleWhole && isMetaWhole) AmountPlacement.BesideTitle else AmountPlacement.LastLine
}
