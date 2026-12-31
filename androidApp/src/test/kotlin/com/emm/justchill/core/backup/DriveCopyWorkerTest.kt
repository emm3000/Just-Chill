package com.emm.justchill.core.backup

import androidx.work.ListenableWorker.Result
import androidx.work.testing.TestListenableWorkerBuilder
import com.emm.justchill.core.domain.shared.backup.LedgerCopier
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.IOException
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class DriveCopyWorkerTest {

    private var failure: DomainException? = null
    private var copyCount: Int = 0

    private val copier: LedgerCopier = object : LedgerCopier {
        override val isCopying: StateFlow<Boolean> = MutableStateFlow(false)
        override suspend fun isCopyPending(): Boolean = true
        override suspend fun deleteEveryCopyAndTurnOff(): Unit = error("the worker deletes nothing")
        override suspend fun copyNow(): Unit = error("the worker copies only what is pending")
        override suspend fun copyIfPending() {
            copyCount++
            failure?.let { reason: DomainException -> throw reason }
        }
    }

    @Before
    fun setUp() {
        startKoin { modules(module { single<LedgerCopier> { copier } }) }
    }

    @After
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun `an order that finds its way copies what is pending`() = runTest {
        assertEquals(Result.success(), resultAfter(failure = null))
        assertEquals(1, copyCount)
    }

    @Test
    fun `a copy with no network is tried again`() = runTest {
        assertEquals(Result.retry(), resultAfter(DomainException.NoNetwork(IOException())))
    }

    @Test
    fun `a copy that Google refuses for a reason of its own is tried again`() = runTest {
        assertEquals(Result.retry(), resultAfter(DomainException.Unknown(IOException())))
    }

    @Test
    fun `a copy without access waits for the person`() = runTest {
        assertEquals(Result.failure(), resultAfter(DomainException.DriveAccessLost()))
    }

    @Test
    fun `a copy that does not fit in the account waits for the person`() = runTest {
        assertEquals(Result.failure(), resultAfter(DomainException.DriveFull()))
    }

    private suspend fun resultAfter(failure: DomainException?): Result {
        this.failure = failure
        return TestListenableWorkerBuilder<DriveCopyWorker>(RuntimeEnvironment.getApplication()).build().doWork()
    }
}
