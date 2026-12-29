package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.presentation.account.AccountSuggestion
import com.emm.justchill.core.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PadAccountChoiceTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val ledger: PadLedger = PadLedger()

    private val plin = AccountSuggestion("Plin", AccountType.Wallet)
    private val storedPlin = Account(AccountId("account-1"), "Plin", AccountType.Wallet)

    @Test
    fun `an account added with one press is the one the movement is saved with`() = padTest { pad ->
        pad.openTheAccounts()
        pad.onIntent(AddTransactionIntent.OnAccountSuggested(plin))
        advanceUntilIdle()
        pad.press("18")
        pad.tap(food)
        advanceUntilIdle()

        assertEquals(storedPlin.accountId, ledger.transactions.written.single().accountId)
    }

    @Test
    fun `an account added with one press closes the sheet`() = padTest { pad ->
        pad.openTheAccounts()
        pad.onIntent(AddTransactionIntent.OnAccountSuggested(plin))
        advanceUntilIdle()

        assertEquals<Account?>(storedPlin, pad.state.value.accountSelected)
        assertNull(pad.state.value.openSheet)
    }

    @Test
    fun `two quick presses add one account`() = padTest { pad ->
        pad.openTheAccounts()
        pad.onIntent(AddTransactionIntent.OnAccountSuggested(plin))
        pad.onIntent(AddTransactionIntent.OnAccountSuggested(AccountSuggestion("BBVA", AccountType.Bank)))
        advanceUntilIdle()

        assertEquals(listOf(yape, bcp, storedPlin), ledger.accounts.value)
    }

    @Test
    fun `an account that could not be added keeps the sheet with its failure`() = padTest { pad ->
        ledger.storedAccounts.refusals = 2
        pad.openTheAccounts()
        repeat(2) {
            pad.onIntent(AddTransactionIntent.OnAccountSuggested(plin))
            advanceUntilIdle()
        }

        assertEquals(AccountAdd(AccountAddProgress.Failed, failureCount = 2), pad.state.value.accountAdd)
        assertEquals(AddTransactionSheet.Account, pad.state.value.openSheet)
        assertEquals<Account?>(yape, pad.state.value.accountSelected)
    }

    @Test
    fun `the failure is gone when the sheet opens again`() = padTest { pad ->
        ledger.storedAccounts.refusals = 1
        pad.openTheAccounts()
        pad.onIntent(AddTransactionIntent.OnAccountSuggested(plin))
        advanceUntilIdle()
        assertEquals(AccountAddProgress.Failed, pad.state.value.accountAdd.progress)

        pad.onIntent(AddTransactionIntent.OnSheetDismissed)
        pad.openTheAccounts()

        assertEquals(AccountAddProgress.Idle, pad.state.value.accountAdd.progress)
    }

    @Test
    fun `an account added late leaves the sheet that was opened meanwhile`() = padTest { pad ->
        ledger.storedAccounts.gate = CompletableDeferred()
        pad.openTheAccounts()
        pad.onIntent(AddTransactionIntent.OnAccountSuggested(plin))
        pad.onIntent(AddTransactionIntent.OnSheetDismissed)
        pad.onIntent(AddTransactionIntent.OnSheetRequested(AddTransactionSheet.Note))

        ledger.storedAccounts.gate.complete(Unit)
        advanceUntilIdle()

        assertEquals<Account?>(storedPlin, pad.state.value.accountSelected)
        assertEquals(AddTransactionSheet.Note, pad.state.value.openSheet)
    }

    @Test
    fun `the suggestions leave out the accounts already there`() = padTest { pad ->
        val offered: List<String> = pad.state.value.accountSuggestions.map(AccountSuggestion::name)

        assertEquals(listOf("Efectivo", "Plin", "Tarjeta de crédito", "Interbank", "BBVA", "Scotiabank"), offered)
    }

    @Test
    fun `an account a restore deleted with the sheet open gives way to one that is there`() = padTest { pad ->
        pad.onIntent(AddTransactionIntent.OnAccountSelected(bcp.accountId))
        pad.openTheAccounts()

        ledger.accounts.value = listOf(yape)
        advanceUntilIdle()
        pad.press("18")
        pad.tap(food)
        advanceUntilIdle()

        assertEquals<Account?>(yape, pad.state.value.accountSelected)
        assertEquals(yape.accountId, ledger.transactions.written.single().accountId)
    }

    @Test
    fun `the sheet of the day follows midnight`() = padTest { pad ->
        pad.onIntent(AddTransactionIntent.OnSheetRequested(AddTransactionSheet.Day))

        ledger.moveTo(LocalDateTime(2026, Month.SEPTEMBER, 1, 0, 0))
        advanceUntilIdle()

        assertEquals(LocalDate(2026, Month.SEPTEMBER, 1), pad.state.value.today)
        assertEquals(LocalDate(2026, Month.SEPTEMBER, 1), pad.state.value.pickerDate)
    }

    private fun AddTransactionViewModel.openTheAccounts() {
        onIntent(AddTransactionIntent.OnSheetRequested(AddTransactionSheet.Account))
    }

    private fun padTest(body: suspend TestScope.(AddTransactionViewModel) -> Unit): TestResult =
        runTest(testDispatcher) {
            val pad: AddTransactionViewModel = ledger.openPad()
            advanceUntilIdle()
            body(pad)
        }
}
