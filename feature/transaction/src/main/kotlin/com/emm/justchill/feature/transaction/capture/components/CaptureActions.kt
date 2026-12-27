package com.emm.justchill.feature.transaction.capture.components

import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.feature.transaction.capture.TransactionSheet

internal class CaptureActions(
    val onAmountChange: (String) -> Unit,
    val onNoteChange: (String) -> Unit,
    val onNoteFocusChange: (Boolean) -> Unit,
    val onTypeChange: (TransactionType) -> Unit,
    val onSheetRequested: (TransactionSheet) -> Unit,
    val onAddNewAccount: () -> Unit,
    val onSave: () -> Unit,
)
