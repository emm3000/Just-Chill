package com.emm.justchill.feature.transaction.capture

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.emm.justchill.core.presentation.amount.TIME_TO_READ_ALREADY_NOTED_MS
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

private const val LONGER_THAN_THE_WAIT_MS: Long = TIME_TO_READ_ALREADY_NOTED_MS * 2

@RunWith(RobolectricTestRunner::class)
class PausedPadTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule(order = 0)
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(testDispatcher)

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val page: PausablePage = PausablePage()
    private val ledger: PadLedger = PadLedger()

    @Test
    fun `the time a pad is paused is not time to read its words`() {
        val pad: AddTransactionViewModel = showToldPad()
        turnTo(Lifecycle.State.RESUMED)
        turnTo(Lifecycle.State.STARTED)
        passTime(LONGER_THAN_THE_WAIT_MS)

        turnTo(Lifecycle.State.RESUMED)
        pad.tap(food)
        passTime(1)

        assertEquals(0, ledger.transactions.rows.size)
    }

    @Test
    fun `the time before a pad is on screen is not time to read its words`() {
        val pad: AddTransactionViewModel = showToldPad()
        passTime(LONGER_THAN_THE_WAIT_MS)

        turnTo(Lifecycle.State.RESUMED)
        pad.tap(food)
        passTime(1)

        assertEquals(0, ledger.transactions.rows.size)
    }

    @Test
    fun `a pad that was paused lets another movement be noted once its words are read`() {
        val pad: AddTransactionViewModel = showToldPad()
        turnTo(Lifecycle.State.RESUMED)
        turnTo(Lifecycle.State.STARTED)
        turnTo(Lifecycle.State.RESUMED)
        passTime(LONGER_THAN_THE_WAIT_MS)

        pad.tap(food)
        passTime(1)

        assertEquals(1, ledger.transactions.rows.size)
    }

    private fun showToldPad(): AddTransactionViewModel {
        val told = SavedStateHandle(mapOf("draft" to """{"amount":"18","isAlreadyNoted":true}"""))
        val pad: AddTransactionViewModel = ledger.openPadOffScreen(told)
        show { AddTransactionScreen(vm = pad, onClose = {}, onSave = {}) }
        return pad
    }

    private fun show(pad: @Composable () -> Unit) {
        turnTo(Lifecycle.State.STARTED)
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides page) { EmmTheme { pad() } }
        }
        passTime(1)
    }

    private fun turnTo(state: Lifecycle.State) {
        composeRule.runOnUiThread { page.lifecycle.currentState = state }
        passTime(1)
    }

    private fun passTime(millis: Long) {
        testDispatcher.scheduler.advanceTimeBy(millis)
        testDispatcher.scheduler.runCurrent()
        composeRule.waitForIdle()
    }
}

private class PausablePage : LifecycleOwner {
    override val lifecycle: LifecycleRegistry = LifecycleRegistry(this)
}
