package com.emm.justchill.feature.loan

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
import com.emm.justchill.feature.loan.addloan.AddLoanLedger
import com.emm.justchill.feature.loan.addloan.AddLoanScreen
import com.emm.justchill.feature.loan.addloan.AddLoanViewModel
import com.emm.justchill.feature.loan.addloan.tap
import com.emm.justchill.feature.loan.addpayment.AddPaymentLedger
import com.emm.justchill.feature.loan.addpayment.AddPaymentScreen
import com.emm.justchill.feature.loan.addpayment.AddPaymentViewModel
import com.emm.justchill.feature.loan.addpayment.anaPays
import com.emm.justchill.feature.loan.addpayment.save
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
    private val debts: AddLoanLedger = AddLoanLedger()
    private val payments: AddPaymentLedger = AddPaymentLedger()

    @Test
    fun `the time a debt pad is paused is not time to read its words`() {
        val pad: AddLoanViewModel = showToldDebtPad()
        turnTo(Lifecycle.State.RESUMED)
        turnTo(Lifecycle.State.STARTED)
        passTime(LONGER_THAN_THE_WAIT_MS)

        turnTo(Lifecycle.State.RESUMED)
        pad.tap("Luis")
        passTime(1)

        assertEquals(0, debts.loans.rows.size)
    }

    @Test
    fun `the time before a debt pad is on screen is not time to read its words`() {
        val pad: AddLoanViewModel = showToldDebtPad()
        passTime(LONGER_THAN_THE_WAIT_MS)

        turnTo(Lifecycle.State.RESUMED)
        pad.tap("Luis")
        passTime(1)

        assertEquals(0, debts.loans.rows.size)
    }

    @Test
    fun `a debt pad that was paused lets another debt be noted once its words are read`() {
        val pad: AddLoanViewModel = showToldDebtPad()
        turnTo(Lifecycle.State.RESUMED)
        turnTo(Lifecycle.State.STARTED)
        turnTo(Lifecycle.State.RESUMED)
        passTime(LONGER_THAN_THE_WAIT_MS)

        pad.tap("Luis")
        passTime(1)

        assertEquals(1, debts.loans.rows.size)
    }

    @Test
    fun `the time a payment pad is paused is not time to read its words`() {
        val pad: AddPaymentViewModel = showToldPaymentPad()
        turnTo(Lifecycle.State.RESUMED)
        turnTo(Lifecycle.State.STARTED)
        passTime(LONGER_THAN_THE_WAIT_MS)

        turnTo(Lifecycle.State.RESUMED)
        pad.save()
        passTime(1)

        assertEquals(0, payments.payments.savedTogether.size)
    }

    @Test
    fun `the time before a payment pad is on screen is not time to read its words`() {
        val pad: AddPaymentViewModel = showToldPaymentPad()
        passTime(LONGER_THAN_THE_WAIT_MS)

        turnTo(Lifecycle.State.RESUMED)
        pad.save()
        passTime(1)

        assertEquals(0, payments.payments.savedTogether.size)
    }

    @Test
    fun `a payment pad that was paused lets another payment be noted once its words are read`() {
        val pad: AddPaymentViewModel = showToldPaymentPad()
        turnTo(Lifecycle.State.RESUMED)
        turnTo(Lifecycle.State.STARTED)
        turnTo(Lifecycle.State.RESUMED)
        passTime(LONGER_THAN_THE_WAIT_MS)

        pad.save()
        passTime(1)

        assertEquals(1, payments.payments.savedTogether.size)
    }

    private fun showToldDebtPad(): AddLoanViewModel {
        val told: SavedStateHandle = stateWithDraft("""{"amount":"50","isAlreadyNoted":true}""")
        val pad: AddLoanViewModel = debts.openPadOffScreen(takenBack = null, savedState = told)
        show { AddLoanScreen(vm = pad, onClose = {}, onSave = {}) }
        return pad
    }

    private fun showToldPaymentPad(): AddPaymentViewModel {
        val told: SavedStateHandle = stateWithDraft("""{"amount":"50","isAlreadyNoted":true}""")
        val pad: AddPaymentViewModel = payments.openPadOffScreen(anaPays, savedState = told)
        show { AddPaymentScreen(vm = pad, onClose = {}, onSave = {}) }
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
