package com.emm.justchill.feature.profile.choose

import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshot
import com.emm.justchill.feature.profile.cloud.CopyMoment

data class RefusedCopy(
    val copy: CloudSnapshot,
    val reason: CopyRefusal,
    val before: CopyMoment?,
    val hasOthers: Boolean,
)
