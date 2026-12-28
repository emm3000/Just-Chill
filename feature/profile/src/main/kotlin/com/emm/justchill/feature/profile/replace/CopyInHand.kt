package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.backup.DatedSnapshot
import com.emm.justchill.core.domain.shared.backup.preview.PreviewedLedger

internal class CopyInHand(val copy: DatedSnapshot, val shown: PreviewedLedger, val isShownPhoneSaved: Boolean)
