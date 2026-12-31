package com.emm.justchill.feature.profile.drive

import com.emm.justchill.core.domain.shared.backup.DriveCopy
import com.emm.justchill.core.domain.shared.backup.DriveCopyFailure
import com.emm.justchill.core.domain.shared.backup.LedgerCopier
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.testing.FakeDriveCopies
import com.emm.justchill.core.testing.FakeDriveCopyMemory
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.time.Instant

internal class FakeLedgerCopier(private val memory: FakeDriveCopyMemory, private val drive: FakeDriveCopies) :
    LedgerCopier {

    override val isCopying: MutableStateFlow<Boolean> = MutableStateFlow(false)
    var isPending: Boolean = true
    var readFailure: DomainException? = null
    var upload: CompletableDeferred<Unit> = CompletableDeferred(Unit)
    var uploadFailure: Pair<DomainException, DriveCopyFailure>? = null
    var copyCount: Int = 0
        private set

    override suspend fun isCopyPending(): Boolean {
        readFailure?.let { failure: DomainException -> throw failure }
        return isPending || memory.ledgerReadAt == null
    }

    override suspend fun copyIfPending(): Unit = copyNow()

    override suspend fun copyNow() {
        isCopying.value = true
        try {
            upload.await()
            uploadFailure?.let { [failure: DomainException, remembered: DriveCopyFailure] ->
                memory.recordFailure(remembered)
                throw failure
            }
            copyCount++
            isPending = false
            memory.recordCopy(READ_AT)
        } finally {
            isCopying.value = false
        }
    }

    override suspend fun turnOffAndDeleteEveryCopy() {
        memory.turnOff()
        val copies: List<DriveCopy> = drive.all()
        memory.forgetLastCopy()
        isPending = true
        copies.forEach { copy: DriveCopy -> drive.delete(copy) }
    }

    companion object {
        val READ_AT: Instant = Instant.parse("2026-12-31T02:40:00Z")
    }
}
