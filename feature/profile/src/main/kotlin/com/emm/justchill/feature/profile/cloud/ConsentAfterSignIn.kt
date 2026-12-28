package com.emm.justchill.feature.profile.cloud

import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

internal class ConsentAfterSignIn(
    private val status: Flow<CloudCopyStatus>,
    private val launch: (suspend () -> Unit) -> Job,
    private val askIfMissing: () -> Unit,
) {
    private var waiting: Job? = null

    fun askOnceSignedIn() {
        stopWaiting()
        waiting = launch {
            status.first { current: CloudCopyStatus ->
                current != CloudCopyStatus.Loading && current != CloudCopyStatus.NeedsAccount
            }
            askIfMissing()
        }
    }

    fun stopWaiting() {
        waiting?.cancel()
    }
}
