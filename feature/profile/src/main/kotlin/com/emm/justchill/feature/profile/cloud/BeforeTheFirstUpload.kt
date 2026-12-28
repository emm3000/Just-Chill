package com.emm.justchill.feature.profile.cloud

import com.emm.justchill.core.domain.shared.backup.cloud.CheckCopiesFromElsewhereUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

internal class BeforeTheFirstUpload(
    private val status: Flow<CloudCopyStatus>,
    private val hasCopiesFromElsewhere: CheckCopiesFromElsewhereUseCase,
    private val launch: (onFailure: () -> Unit, block: suspend () -> Unit) -> Job,
    private val setLooking: (Boolean) -> Unit,
    private val offerCopies: () -> Unit,
    private val askConsentIfMissing: () -> Unit,
) {
    private var waiting: Job? = null

    fun decideOnceSignedIn() {
        stopWaiting()
        waiting = launch(::offerCopiesUnread) {
            status.first { current: CloudCopyStatus ->
                current != CloudCopyStatus.Loading && current != CloudCopyStatus.NeedsAccount
            }
            decide()
        }
    }

    fun decideNow() {
        stopWaiting()
        waiting = launch(::offerCopiesUnread) { decide() }
    }

    fun stopWaiting() {
        waiting?.cancel()
        setLooking(false)
    }

    private suspend fun decide() {
        setLooking(true)
        val shouldOfferCopies: Boolean = hasCopiesFromElsewhere()
        setLooking(false)
        if (shouldOfferCopies) offerCopies() else askConsentIfMissing()
    }

    private fun offerCopiesUnread() {
        setLooking(false)
        offerCopies()
    }
}
