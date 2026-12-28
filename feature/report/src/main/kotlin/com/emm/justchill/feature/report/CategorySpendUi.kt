package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.shared.Money

data class CategorySpendUi(
    val name: String,
    val iconId: String?,
    val colorId: String?,
    val spend: Money,
    val wholePercent: Int,
) {

    val percentText: String
        get() = if (wholePercent == 0) "<\u00A01\u00A0%" else "$wholePercent\u00A0%"
}
