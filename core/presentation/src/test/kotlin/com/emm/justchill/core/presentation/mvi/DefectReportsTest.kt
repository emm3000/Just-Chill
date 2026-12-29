package com.emm.justchill.core.presentation.mvi

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.logging.DiagnosticsLogger
import com.emm.justchill.core.testing.MainDispatcherRule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class DefectReportsTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val reports: MutableList<Report> = mutableListOf()
    private val defect = IllegalStateException("S/ 1,234.50 for Ana")

    @Before
    fun setUp() {
        DefectReports.sendTo(loggerThat { message: String, cause: Throwable? -> reports += Report(message, cause) })
    }

    @After
    fun tearDown() {
        DefectReports.sendTo(null)
    }

    @Test
    fun `a defect in a block is reported with its cause`() = runTest {
        ReportingViewModel().runSafe { throw defect }
        advanceUntilIdle()

        assertSame(defect, reports.single().cause?.cause)
    }

    @Test
    fun `a defect whose onError returns null is reported`() = runTest {
        ReportingViewModel().runSafeInSilence { throw defect }
        advanceUntilIdle()

        assertSame(defect, reports.single().cause?.cause)
    }

    @Test
    fun `a defect a repository already typed is reported as it came`() = runTest {
        val typed = DomainException.Unknown(defect)

        ReportingViewModel().runSafe { throw typed }
        advanceUntilIdle()

        assertSame(typed, reports.single().cause)
    }

    @Test
    fun `the words of a report never quote the defect`() = runTest {
        ReportingViewModel().runSafe { throw defect }
        advanceUntilIdle()

        assertEquals("a ViewModel caught a defect", reports.single().message)
    }

    @Test
    fun `a collector that keeps failing is reported after its last retry`() = runTest {
        val reportedBeforeEachRead: MutableList<Int> = mutableListOf()

        ReportingViewModel().collectSafe(
            flow {
                reportedBeforeEachRead += reports.size
                throw defect
            },
        )
        advanceUntilIdle()

        assertEquals(listOf(0, 0, 0, 0), reportedBeforeEachRead)
        assertEquals(1, reports.size)
    }

    @Test
    fun `a collector that recovers on its retry reports nothing`() = runTest {
        var reads: Int = 0

        ReportingViewModel().collectSafe(
            flow {
                reads++
                if (reads == 1) throw defect
                emit(Unit)
            },
        )
        advanceUntilIdle()

        assertEquals(2, reads)
        assertEquals(emptyList(), reports)
    }

    @Test
    fun `a failure of the database that is a defect is reported`() = runTest {
        val missingColumn = DomainException.DatabaseReadError(RuntimeException("no such column"), isDefect = true)

        ReportingViewModel().runSafe { throw missingColumn }
        advanceUntilIdle()

        assertSame(missingColumn, reports.single().cause)
    }

    @Test
    fun `expected failures are not reported`() = runTest {
        val viewModel = ReportingViewModel()
        val expected: List<DomainException> = listOf(
            DomainException.ValidationError("no amount"),
            DomainException.DatabaseError(RuntimeException("database is locked"), isDefect = false),
            DomainException.NetworkUnavailable(RuntimeException("no net")),
        )

        expected.forEach { failure: DomainException -> viewModel.runSafe { throw failure } }
        advanceUntilIdle()

        assertEquals(emptyList(), reports)
    }

    @Test
    fun `a cancel is not reported`() = runTest {
        ReportingViewModel().runSafe { throw CancellationException("the screen closed") }
        advanceUntilIdle()

        assertEquals(emptyList(), reports)
    }

    @Test
    fun `a logger that throws does not lose the effect`() = runTest {
        DefectReports.sendTo(loggerThat { _: String, _: Throwable? -> error("the logger broke") })
        val viewModel = ReportingViewModel()
        val effects: List<ReportedEffect> = effectsOf(viewModel)

        viewModel.runSafe { throw defect }
        advanceUntilIdle()
        runCurrent()

        assertSame(defect, effects.singleOrNull()?.error?.cause)
    }

    @Test
    fun `what onError says of a defect comes before its report`() = runTest {
        ReportingViewModel().runSafeSaying({ reports += Report("the people could not be read", it) }) { throw defect }
        advanceUntilIdle()

        assertEquals(
            listOf("the people could not be read", "a ViewModel caught a defect"),
            reports.map(Report::message),
        )
    }

    @Test
    fun `a defect whose onError throws is still reported`() {
        assertFailsWith<IllegalArgumentException> {
            runTest {
                ReportingViewModel().runSafeSaying({ throw IllegalArgumentException("onError broke") }) { throw defect }
                advanceUntilIdle()
            }
        }

        assertSame(defect, reports.single().cause?.cause)
    }

    private fun TestScope.effectsOf(viewModel: ReportingViewModel): List<ReportedEffect> {
        val effects: MutableList<ReportedEffect> = mutableListOf()
        backgroundScope.launch { viewModel.effect.collect(effects::add) }
        runCurrent()
        return effects
    }
}

private class Report(val message: String, val cause: Throwable?)

private fun loggerThat(onWarn: (String, Throwable?) -> Unit): DiagnosticsLogger = object : DiagnosticsLogger {
    override fun warn(message: String, throwable: Throwable?) = onWarn(message, throwable)
}

private object ReportingState : UiState

private object ReportingIntent : UiIntent

private class ReportedEffect(val error: DomainException) : UiEffect

private class ReportingViewModel : MviViewModel<ReportingState, ReportingIntent, ReportedEffect>(ReportingState) {

    override fun onIntent(intent: ReportingIntent) = Unit

    fun runSafe(block: suspend () -> Unit): Job = launchSafe(onError = ::ReportedEffect, block = block)

    fun runSafeInSilence(block: suspend () -> Unit): Job = launchSafe(onError = { null }, block = block)

    fun runSafeSaying(onFailure: (DomainException) -> Unit, block: suspend () -> Unit): Job = launchSafe(
        onError = { failure: DomainException ->
            onFailure(failure)
            null
        },
        block = block,
    )

    fun collectSafe(source: Flow<Unit>): Job = source.launchSafeIn(onError = ::ReportedEffect)
}
