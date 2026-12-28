package com.emm.justchill.core.domain.shared.backup.preview

import kotlinx.datetime.LocalDate

data class RestorePreview(
    val copyDay: LocalDate,
    val phone: LedgerFigures,
    val copy: LedgerFigures,
    val onlyOnPhone: OnlyOnPhone,
    val leftAlone: LeftAlone,
    val isPhoneUntouched: Boolean,
)
