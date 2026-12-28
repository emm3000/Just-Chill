package com.emm.justchill.feature.transaction.capture.components

import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money

internal sealed interface CategoryChipPress {

    data class Save(val amount: Money) : CategoryChipPress

    data class Choose(val chosen: CategoryId?) : CategoryChipPress
}
