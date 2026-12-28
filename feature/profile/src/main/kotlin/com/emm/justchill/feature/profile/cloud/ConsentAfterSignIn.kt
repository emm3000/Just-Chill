package com.emm.justchill.feature.profile.cloud

import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

internal class ConsentAfterSignIn(
    private val status: Flow<CloudCopyStatus>,
    private val launch: (suspend () -> Unit) -> Job,
    private val ask: () -> Unit,
) {
    private var waiting: Job? = null

    fun askOnceSignedIn() {
        stopWaiting()
        waiting = launch { if (isConsentMissingOnceSignedIn()) ask() }
    }

    fun stopWaiting() {
        waiting?.cancel()
    }

    private suspend fun isConsentMissingOnceSignedIn(): Boolean {
        val settled: CloudCopyStatus = status.first { current: CloudCopyStatus ->
            current != CloudCopyStatus.Loading && current != CloudCopyStatus.NeedsAccount
        }
        return settled == CloudCopyStatus.ConsentPending
    }
}
