package com.emm.justchill.feature.report.categoryreport

import com.emm.justchill.core.domain.shared.Money
import kotlinx.datetime.LocalDate

data class CategoryMovementUi(
    val transactionId: String,
    val note: String,
    val date: LocalDate,
    val accountName: String,
    val amount: Money,
)
