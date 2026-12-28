package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth

data class SavedMovement(
    val month: YearMonth,
    val amount: Money,
    val categoryName: String?,
    val undoable: UndoableSave?,
)
