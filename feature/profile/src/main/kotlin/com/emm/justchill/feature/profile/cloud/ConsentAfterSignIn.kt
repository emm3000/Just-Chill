package com.emm.justchill.feature.profile.cloud

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

internal suspend fun Flow<CloudCopyStatus>.isConsentMissingOnceSignedIn(): Boolean {
    val settled: CloudCopyStatus = first { status: CloudCopyStatus ->
        status != CloudCopyStatus.Loading && status != CloudCopyStatus.NeedsAccount
    }
    return settled == CloudCopyStatus.ConsentPending
}
