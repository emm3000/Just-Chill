package com.emm.justchill.core.backup

import kotlin.time.Instant

internal data class UploadToAccount(val userId: String, val takenAt: Instant, val settledBefore: Long?)
