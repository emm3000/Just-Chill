package com.emm.justchill.feature.account

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.account.CreateAccountUseCase
import com.emm.justchill.core.domain.account.DeleteAccountUseCase
import com.emm.justchill.core.domain.account.UpdateAccountUseCase
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.presentation.account.AccountSuggestion
import com.emm.justchill.core.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val WRITE_FAILURE: String = "Hubo un problema guardando tu data"

class AccountsViewModelTest {

    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(dispatcher)

    private val accounts = FakeAccounts(yape, cash)
    private val movements = FakeMovements()
    private val plin: AccountSuggestion = AccountSuggestion("Plin", AccountType.Wallet)

    private fun TestScope.openPage(): AccountsViewModel {
        val viewModel = AccountsViewModel(
            accountRepository = accounts,
            movementCountsRepository = accounts,
            createAccount = CreateAccountUseCase(
                accounts,
                object : UniqueIdProvider {
                    override val id: String get() = "new-${accounts.stored.value.size}"
                },
            ),
            updateAccount = UpdateAccountUseCase(accounts),
            deleteAccount = DeleteAccountUseCase(accounts, movements),
        )
        advanceUntilIdle()
        return viewModel
    }

    private fun TestScope.send(viewModel: AccountsViewModel, vararg intents: AccountsIntent) {
        intents.forEach(viewModel::onIntent)
        advanceUntilIdle()
    }

    private fun TestScope.recordPages(viewModel: AccountsViewModel): List<AccountsPage> {
        val pages: MutableList<AccountsPage> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.state.collect { state: AccountsUiState ->
                if (state.page !=
                    pages.lastOrNull()
                ) {
                    pages += state.page
                }
            }
        }
        return pages
    }

    private fun TestScope.recordEffects(viewModel: AccountsViewModel): List<AccountsEffect> {
        val effects: MutableList<AccountsEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effect.collect { effects += it } }
        return effects
    }

    private fun namesStored(): List<String> = accounts.stored.value.map(Account::name)

    private fun loaded(hasFailedRead: Boolean): AccountsPage =
        AccountsPage.Loaded(listOf(AccountRowUi(yape, 0), AccountRowUi(cash, 0)), hasFailedRead)

    @Test
    fun `each account shows how many movements it has`() = runTest(dispatcher) {
        accounts.counts.value = mapOf(yape.accountId to 214)

        val viewModel: AccountsViewModel = openPage()

        assertEquals(loadedWith(yape to 214, cash to 0).page, viewModel.state.value.page)
    }

    @Test
    fun `a retry goes from the failure to loading and to the accounts`() = runTest(dispatcher) {
        accounts.isCountReadable.value = false
        val viewModel: AccountsViewModel = openPage()
        val pages: List<AccountsPage> = recordPages(viewModel)

        accounts.isCountReadable.value = true
        send(viewModel, AccountsIntent.RetryClicked)

        assertEquals(listOf(AccountsPage.Unreadable, AccountsPage.Loading, loaded(hasFailedRead = false)), pages)
    }

    @Test
    fun `a retry that fails too goes back to the failure`() = runTest(dispatcher) {
        accounts.isCountReadable.value = false
        val viewModel: AccountsViewModel = openPage()
        val pages: List<AccountsPage> = recordPages(viewModel)

        send(viewModel, AccountsIntent.RetryClicked)

        assertEquals(
            listOf<AccountsPage>(AccountsPage.Unreadable, AccountsPage.Loading, AccountsPage.Unreadable),
            pages,
        )
    }

    @Test
    fun `a read that fails over the accounts keeps them`() = runTest(dispatcher) {
        val viewModel: AccountsViewModel = openPage()
        val pages: List<AccountsPage> = recordPages(viewModel)

        accounts.isCountReadable.value = false
        advanceUntilIdle()
        send(viewModel, AccountsIntent.RetryClicked)

        assertEquals(listOf(loaded(hasFailedRead = false), loaded(hasFailedRead = true)), pages)
    }

    @Test
    fun `old accounts and their notice stay in sight until the retry answers`() = runTest(dispatcher) {
        val viewModel: AccountsViewModel = openPage()
        accounts.isCountReadable.value = false
        advanceUntilIdle()
        val pages: List<AccountsPage> = recordPages(viewModel)

        accounts.counts.value = mapOf(yape.accountId to 214)
        accounts.isCountReadable.value = true
        send(viewModel, AccountsIntent.RetryClicked)

        assertEquals(listOf(loaded(hasFailedRead = true), loadedWith(yape to 214, cash to 0).page), pages)
    }

    @Test
    fun `what is typed in the editor stays while the accounts are read again`() = runTest(dispatcher) {
        val viewModel: AccountsViewModel = openPage()
        accounts.isCountReadable.value = false
        advanceUntilIdle()
        send(viewModel, AccountsIntent.AccountClicked(yape), AccountsIntent.NameChanged("Yape Ana"))

        accounts.isCountReadable.value = true
        send(viewModel, AccountsIntent.ScreenShown)

        assertEquals("Yape Ana", viewModel.state.value.editor?.name)
    }

    @Test
    fun `coming back reads again what failed`() = runTest(dispatcher) {
        accounts.isCountReadable.value = false
        val viewModel: AccountsViewModel = openPage()

        accounts.isCountReadable.value = true
        send(viewModel, AccountsIntent.ScreenShown)

        assertEquals(loaded(hasFailedRead = false), viewModel.state.value.page)
    }

    @Test
    fun `coming back to a page that was read starts no other read`() = runTest(dispatcher) {
        val viewModel: AccountsViewModel = openPage()

        send(viewModel, AccountsIntent.ScreenShown)

        assertEquals(1, accounts.countReads)
    }

    @Test
    fun `a second press while it retries starts no other read`() = runTest(dispatcher) {
        accounts.isCountReadable.value = false
        val viewModel: AccountsViewModel = openPage()
        val readsBefore: Int = accounts.countReads

        viewModel.onIntent(AccountsIntent.RetryClicked)
        runCurrent()
        viewModel.onIntent(AccountsIntent.RetryClicked)
        runCurrent()

        assertEquals(readsBefore + 1, accounts.countReads)
    }

    @Test
    fun `a suggestion is added with one press`() = runTest(dispatcher) {
        val viewModel: AccountsViewModel = openPage()
        val effects: List<AccountsEffect> = recordEffects(viewModel)

        send(viewModel, AccountsIntent.SuggestionClicked(plin))

        assertEquals(Account(AccountId("new-2"), "Plin", AccountType.Wallet), accounts.stored.value.last())
        assertEquals(listOf<AccountsEffect>(AccountsEffect.AccountAdded(AccountId("new-2"))), effects)
    }

    @Test
    fun `two quick presses on one suggestion add one account`() = runTest(dispatcher) {
        val viewModel: AccountsViewModel = openPage()

        send(viewModel, AccountsIntent.SuggestionClicked(plin), AccountsIntent.SuggestionClicked(plin))

        assertEquals(listOf("Yape", "Efectivo", "Plin"), namesStored())
    }

    @Test
    fun `two suggestions pressed together are both added and leave the page once`() = runTest(dispatcher) {
        val viewModel: AccountsViewModel = openPage()
        val effects: List<AccountsEffect> = recordEffects(viewModel)

        send(
            viewModel,
            AccountsIntent.SuggestionClicked(plin),
            AccountsIntent.SuggestionClicked(AccountSuggestion("BBVA", AccountType.Bank)),
        )

        assertEquals(listOf("Yape", "Efectivo", "Plin", "BBVA"), namesStored())
        val lastAdded: AccountId = accounts.stored.value.last().accountId
        assertEquals(listOf<AccountsEffect>(AccountsEffect.AccountAdded(lastAdded)), effects)
    }

    @Test
    fun `of two suggestions, the one that fails keeps the page open to say so, whichever ends last`() =
        runTest(dispatcher) {
            listOf(true to false, false to true).forEach { [isFirstWritten: Boolean, isSecondWritten: Boolean] ->
                accounts.stored.value = listOf(yape, cash)
                val viewModel: AccountsViewModel = openPage()
                val effects: List<AccountsEffect> = recordEffects(viewModel)
                val first: CompletableDeferred<Unit> = CompletableDeferred()
                val second: CompletableDeferred<Unit> = CompletableDeferred()
                accounts.heldWrite = first
                send(viewModel, AccountsIntent.SuggestionClicked(plin))
                accounts.heldWrite = second
                send(viewModel, AccountsIntent.SuggestionClicked(AccountSuggestion("BBVA", AccountType.Bank)))

                accounts.canWrite = isFirstWritten
                first.complete(Unit)
                advanceUntilIdle()
                accounts.canWrite = isSecondWritten
                second.complete(Unit)
                advanceUntilIdle()

                val stored: String = if (isFirstWritten) "Plin" else "BBVA"
                assertEquals(listOf("Yape", "Efectivo", stored), namesStored())
                assertTrue(viewModel.state.value.suggestionAdd.hasFailed)
                assertEquals(emptyList(), effects, stored)
            }
        }

    @Test
    fun `a press on a suggestion that was just added says nothing`() = runTest(dispatcher) {
        val viewModel: AccountsViewModel = openPage()
        send(viewModel, AccountsIntent.SuggestionClicked(plin))

        send(viewModel, AccountsIntent.SuggestionClicked(plin))

        assertEquals(listOf("Yape", "Efectivo", "Plin"), namesStored())
        assertEquals(false to 0, viewModel.state.value.suggestionAdd.run { hasFailed to failureCount })
    }

    @Test
    fun `an account just added keeps its suggestion, marked, until the next visit`() = runTest(dispatcher) {
        val viewModel: AccountsViewModel = openPage()
        val offered: List<AccountSuggestion> = viewModel.state.value.suggestions

        send(viewModel, AccountsIntent.SuggestionClicked(plin))

        val open: AccountsUiState = viewModel.state.value
        assertEquals(offered, open.suggestions)
        assertEquals(setOf(plin), open.suggestionsAdded)
        assertEquals(listOf("Yape", "Efectivo"), open.listed.map { row: AccountRowUi -> row.account.name })
        assertEquals(listOf("Plin"), open.justAdded.map { row: AccountRowUi -> row.account.name })
        val nextVisit: AccountsUiState = openPage().state.value
        assertEquals(offered - plin, nextVisit.suggestions)
        assertEquals(emptySet(), nextVisit.suggestionsAdded)
        assertEquals(listOf("Yape", "Efectivo", "Plin"), nextVisit.listed.map { row -> row.account.name })
    }

    @Test
    fun `an account just added joins the list once the editor writes`() = runTest(dispatcher) {
        accounts.stored.value = listOf(cash)
        val viewModel: AccountsViewModel = openPage()
        send(viewModel, AccountsIntent.SuggestionClicked(plin))

        send(viewModel, AccountsIntent.AccountClicked(cash), AccountsIntent.DeleteClicked)

        val left: AccountsUiState = viewModel.state.value
        assertEquals(listOf("Plin"), left.listed.map { row: AccountRowUi -> row.account.name })
        assertEquals(emptyList(), left.justAdded)
    }

    @Test
    fun `an account just added is in the list when the page is taken again`() = runTest(dispatcher) {
        val viewModel: AccountsViewModel = openPage()
        send(viewModel, AccountsIntent.SuggestionClicked(plin))

        send(viewModel, AccountsIntent.ScreenShown)

        val again: AccountsUiState = viewModel.state.value
        assertEquals(listOf("Yape", "Efectivo", "Plin"), again.listed.map { row: AccountRowUi -> row.account.name })
        assertEquals(emptyList(), again.justAdded)
    }

    @Test
    fun `an account added after the read failed marks its chip until a read brings it`() = runTest(dispatcher) {
        val viewModel: AccountsViewModel = openPage()
        accounts.isCountReadable.value = false
        advanceUntilIdle()

        send(viewModel, AccountsIntent.SuggestionClicked(plin))
        assertEquals(setOf(plin), viewModel.state.value.suggestionsAdded)

        accounts.isCountReadable.value = true
        send(viewModel, AccountsIntent.RetryClicked)
        val added: Account = accounts.stored.value.last()
        send(viewModel, AccountsIntent.AccountClicked(added), AccountsIntent.DeleteClicked)
        assertTrue(plin in viewModel.state.value.suggestions)
        assertEquals(emptySet(), viewModel.state.value.suggestionsAdded)
    }

    @Test
    fun `a suggestion that could not be added says so beside the chips`() = runTest(dispatcher) {
        accounts.canWrite = false
        val viewModel: AccountsViewModel = openPage()
        val effects: List<AccountsEffect> = recordEffects(viewModel)

        send(viewModel, AccountsIntent.SuggestionClicked(plin))
        send(viewModel, AccountsIntent.SuggestionClicked(plin))

        assertEquals(
            SuggestionAddUi(tapped = setOf(plin), hasFailed = true, failureCount = 2),
            viewModel.state.value.suggestionAdd,
        )
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `another one is saved with the name and the type that were chosen`() = runTest(dispatcher) {
        val viewModel: AccountsViewModel = openPage()
        val effects: List<AccountsEffect> = recordEffects(viewModel)

        send(
            viewModel,
            AccountsIntent.OtherClicked,
            AccountsIntent.TypeSelected(AccountType.Investment),
            AccountsIntent.SaveClicked(" Caja Arequipa "),
        )

        assertEquals(Account(AccountId("new-2"), "Caja Arequipa", AccountType.Investment), accounts.stored.value.last())
        assertNull(viewModel.state.value.editor)
        assertEquals(listOf<AccountsEffect>(AccountsEffect.AccountAdded(AccountId("new-2"))), effects)
    }

    @Test
    fun `a name with nothing but spaces is missing`() = runTest(dispatcher) {
        val viewModel: AccountsViewModel = openPage()

        send(viewModel, AccountsIntent.OtherClicked, AccountsIntent.SaveClicked("  "))

        assertEquals(AccountEditorProblem.NameMissing, viewModel.state.value.editor?.problem)
        assertEquals(listOf("Yape", "Efectivo"), namesStored())
    }

    @Test
    fun `a repeated name is refused in the editor`() = runTest(dispatcher) {
        val viewModel: AccountsViewModel = openPage()

        send(viewModel, AccountsIntent.OtherClicked, AccountsIntent.SaveClicked("yape"))

        assertEquals(AccountEditorProblem.NameTaken, viewModel.state.value.editor?.problem)
        assertEquals(listOf("Yape", "Efectivo"), namesStored())
    }

    @Test
    fun `typing takes the problem away`() = runTest(dispatcher) {
        val viewModel: AccountsViewModel = openPage()
        send(viewModel, AccountsIntent.OtherClicked, AccountsIntent.SaveClicked(""))
        assertNotNull(viewModel.state.value.editor?.problem)

        send(viewModel, AccountsIntent.NameChanged("C"))

        assertNull(viewModel.state.value.editor?.problem)
    }

    @Test
    fun `an edit saves the name and the type together`() = runTest(dispatcher) {
        val viewModel: AccountsViewModel = openPage()

        send(
            viewModel,
            AccountsIntent.AccountClicked(yape),
            AccountsIntent.TypeSelected(AccountType.CreditCard),
            AccountsIntent.SaveClicked("BCP débito"),
        )

        val edited: Account = Account(yape.accountId, "BCP débito", AccountType.CreditCard)
        assertEquals(listOf(edited, cash), accounts.stored.value)
        assertNull(viewModel.state.value.editor)
    }

    @Test
    fun `an edit that fails keeps what was typed`() = runTest(dispatcher) {
        accounts.canWrite = false
        val viewModel: AccountsViewModel = openPage()

        send(
            viewModel,
            AccountsIntent.AccountClicked(yape),
            AccountsIntent.SaveClicked("Yape personal"),
        )

        val kept: AccountEditorUi = AccountEditorUi(
            stored = yape,
            name = "Yape personal",
            problem = AccountEditorProblem.WriteFailed(WRITE_FAILURE),
            failureCount = 1,
        )
        assertEquals(kept, viewModel.state.value.editor)
    }

    @Test
    fun `closing the editor writes nothing`() = runTest(dispatcher) {
        val viewModel: AccountsViewModel = openPage()

        send(
            viewModel,
            AccountsIntent.AccountClicked(yape),
            AccountsIntent.NameChanged("Otro"),
            AccountsIntent.EditorDismissed,
        )

        assertNull(viewModel.state.value.editor)
        assertEquals(listOf(yape, cash), accounts.stored.value)
    }

    @Test
    fun `the editor stays open until its save ends`() = runTest(dispatcher) {
        accounts.heldWrite = CompletableDeferred()
        val viewModel: AccountsViewModel = openPage()
        send(viewModel, AccountsIntent.AccountClicked(yape), AccountsIntent.SaveClicked("Yape personal"))

        send(viewModel, AccountsIntent.EditorDismissed, AccountsIntent.DeleteClicked)

        assertEquals(AccountEditorTask.Saving, viewModel.state.value.editor?.task)
        accounts.heldWrite?.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf("Yape personal", "Efectivo"), namesStored())
    }

    @Test
    fun `what is stored is the name that came with the save`() = runTest(dispatcher) {
        val viewModel: AccountsViewModel = openPage()

        send(
            viewModel,
            AccountsIntent.AccountClicked(yape),
            AccountsIntent.NameChanged("Yape An"),
            AccountsIntent.SaveClicked("Yape Ana"),
        )

        assertEquals(listOf("Yape Ana", "Efectivo"), namesStored())
    }

    @Test
    fun `a name changed while another is saved is not the one stored`() = runTest(dispatcher) {
        accounts.heldWrite = CompletableDeferred()
        val viewModel: AccountsViewModel = openPage()
        send(viewModel, AccountsIntent.AccountClicked(yape), AccountsIntent.SaveClicked("Yape personal"))

        send(viewModel, AccountsIntent.NameChanged("Yape"))

        assertEquals("Yape", viewModel.state.value.editor?.name)
        accounts.heldWrite?.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf("Yape personal", "Efectivo"), namesStored())
    }

    @Test
    fun `a name too long to have been accepted is not stored`() = runTest(dispatcher) {
        val viewModel: AccountsViewModel = openPage()

        send(viewModel, AccountsIntent.AccountClicked(yape), AccountsIntent.SaveClicked("a".repeat(31)))

        assertEquals(AccountEditorProblem.NameTooLong, viewModel.state.value.editor?.problem)
        assertEquals(listOf("Yape", "Efectivo"), namesStored())
    }

    @Test
    fun `a refused name says why without becoming the name`() = runTest(dispatcher) {
        val viewModel: AccountsViewModel = openPage()

        send(viewModel, AccountsIntent.AccountClicked(yape), AccountsIntent.NameRefused("a".repeat(31)))

        assertEquals(AccountEditorProblem.NameTooLong, viewModel.state.value.editor?.problem)
        assertEquals("Yape", viewModel.state.value.editor?.name)
    }

    @Test
    fun `a name refused only because of a save that has ended has no problem`() = runTest(dispatcher) {
        val viewModel: AccountsViewModel = openPage()

        send(viewModel, AccountsIntent.AccountClicked(yape), AccountsIntent.NameRefused("Yape A"))

        assertNull(viewModel.state.value.editor?.problem)
    }

    @Test
    fun `an account with no movements is deleted with one press`() = runTest(dispatcher) {
        val viewModel: AccountsViewModel = openPage()

        send(viewModel, AccountsIntent.AccountClicked(yape), AccountsIntent.DeleteClicked)

        assertEquals(listOf(cash), accounts.stored.value)
        assertNull(viewModel.state.value.editor)
    }

    @Test
    fun `a deletion refused by a movement the page had not read says why`() = runTest(dispatcher) {
        movements.liveCount = 1L
        val viewModel: AccountsViewModel = openPage()

        send(viewModel, AccountsIntent.AccountClicked(yape), AccountsIntent.DeleteClicked)

        val reason: String = "Esta cuenta tiene movimientos. Bórralos o muévelos antes de eliminarla"
        assertEquals(AccountEditorProblem.WriteFailed(reason), viewModel.state.value.editor?.problem)
        assertEquals(listOf(yape, cash), accounts.stored.value)
    }
}
