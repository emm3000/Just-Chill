package com.emm.justchill.feature.profile.cloud

import com.emm.justchill.core.domain.auth.SessionStatus
import com.emm.justchill.core.domain.shared.backup.BackupHealth
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.cloud.CopyInAccount
import com.emm.justchill.core.domain.shared.backup.cloud.FindCopyInAccountUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update

internal class CopyLookup(private val findCopyInAccount: FindCopyInAccountUseCase) {

    private val visits: MutableStateFlow<PageVisits> = MutableStateFlow(PageVisits(count = 0, isShown = false))

    fun onPageShown() {
        visits.update { visits: PageVisits -> PageVisits(count = visits.count + 1, isShown = true) }
    }

    fun onPageHidden() {
        visits.update { visits: PageVisits -> visits.copy(isShown = false) }
    }

    operator fun invoke(session: Flow<SessionStatus>, health: Flow<BackupHealth>): Flow<CopyFound?> =
        combine(session, health, visits, ::copyToFind)
            .distinctUntilChanged()
            .transformLatest<CopyToFind?, CopyFound?> { copy: CopyToFind? ->
                if (copy != null) emit(CopyFound(copy.mark, findCopyInAccount(copy.userId, copy.mark)))
            }
            .onStart { emit(null) }
}

internal data class CopyFound(val mark: BackupMark, val place: CopyInAccount)

private data class PageVisits(val count: Int, val isShown: Boolean)

private data class CopyToFind(val userId: String, val mark: BackupMark, val visit: Int)

private fun copyToFind(session: SessionStatus, health: BackupHealth, visits: PageVisits): CopyToFind? {
    val userId: String? = (session as? SessionStatus.Authenticated)?.user?.userId
    val mark: BackupMark? = health.mark
    val canLook: Boolean = visits.isShown && health.canUploadToDestination
    return if (canLook && userId != null && mark != null) CopyToFind(userId, mark, visits.count) else null
}
