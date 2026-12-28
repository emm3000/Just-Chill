package com.emm.justchill.core.domain.shared.backup.cloud

import com.emm.justchill.core.domain.shared.backup.DatedSnapshot

data class VerifiedCloudSnapshot(val source: CloudSnapshot, val datedSnapshot: DatedSnapshot)
