package com.emm.justchill.feature.transaction.capture.components

import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.category.SelectableCategory

internal data class CaptureValues(
    val amount: String,
    val note: String,
    val isNoteFocused: Boolean,
    val transactionType: TransactionType,
    val category: SelectableCategory?,
    val accountName: String?,
    val hasNoAccounts: Boolean,
    val dateLabel: String,
)
