package com.emm.justchill.feature.profile.replace

import com.emm.justchill.core.domain.shared.backup.DatedSnapshot
import com.emm.justchill.core.domain.shared.backup.RestoreOutcome
import com.emm.justchill.core.domain.shared.backup.preview.PreviewedLedger

internal class CopyInHand(
    val copy: DatedSnapshot,
    val restore: suspend (PreviewedLedger) -> RestoreOutcome,
    val shown: PreviewedLedger,
    val isShownPhoneSaved: Boolean,
) {
    fun shownAgain(shown: PreviewedLedger, isShownPhoneSaved: Boolean = false): CopyInHand =
        CopyInHand(copy, restore, shown, isShownPhoneSaved)
}
