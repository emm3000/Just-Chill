package com.emm.justchill.feature.transaction.edit

import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.category.SelectableCategory

sealed interface CategoryEdit {

    data class Picked(val category: SelectableCategory) : CategoryEdit

    data class Removed(val type: TransactionType) : CategoryEdit
}
