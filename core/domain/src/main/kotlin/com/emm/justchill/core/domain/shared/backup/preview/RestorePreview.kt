package com.emm.justchill.core.domain.shared.backup.preview

import kotlinx.datetime.LocalDateTime

data class RestorePreview(
    val copyTakenAt: LocalDateTime,
    val phone: LedgerFigures,
    val copy: LedgerFigures,
    val unreadRowsOfCopy: Int,
    val onlyOnPhone: OnlyOnPhone,
    val leftAlone: LeftAlone,
    val isPhoneUntouched: Boolean,
)
