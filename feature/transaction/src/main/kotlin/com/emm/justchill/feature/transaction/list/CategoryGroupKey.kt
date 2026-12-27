package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.transaction.TransactionType

data class CategoryGroupKey(val type: TransactionType, val categoryId: CategoryId?) : LedgerGroupKey
