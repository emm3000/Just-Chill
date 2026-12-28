package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.shared.Money

data class CategorySpendUi(
    val categoryId: String?,
    val name: String,
    val iconId: String?,
    val colorId: String?,
    val spend: Money,
    val wholePercent: Int,
) {

    val percentText: String
        get() = percentText(wholePercent)
}
