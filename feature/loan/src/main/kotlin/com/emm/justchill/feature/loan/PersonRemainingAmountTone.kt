package com.emm.justchill.feature.loan

import com.emm.justchill.core.presentation.loan.PersonRemainingTone
import com.emm.justchill.core.ui.atoms.AmountTone

internal fun PersonRemainingTone.amountTone(): AmountTone = when (this) {
    PersonRemainingTone.Muted -> AmountTone.Mute
    PersonRemainingTone.Positive -> AmountTone.Pos
    PersonRemainingTone.Neutral -> AmountTone.Neutral
}
