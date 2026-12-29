package com.emm.justchill.feature.account

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.CreateAccountUseCase
import com.emm.justchill.core.domain.account.DeleteAccountUseCase
import com.emm.justchill.core.domain.account.UpdateAccountUseCase
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.coroutines.CompletableDeferred
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val WITHIN_A_DOUBLE_TAP_MILLIS: Long = 60L

private const val AFTER_A_DOUBLE_TAP_MILLIS: Long = 600L

private val gapsMillis: List<Long> = listOf(10L, 60L, 150L, 299L, 301L, 600L, 1_000L)

@RunWith(RobolectricTestRunner::class)
class QuickTapsOnTheChipsTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var accounts: FakeAccounts = FakeAccounts(yape)
    private var viewModel: AccountsViewModel by mutableStateOf(viewModelOver(accounts))

    @Test
    fun `a double tap on a chip adds one account`() {
        showAccounts()
        val lowInTheChip: Offset = boundsOf("BBVA").run { Offset(center.x, bottom - 10f) }

        tapAt(lowInTheChip)
        tapAt(lowInTheChip)

        assertEquals(listOf("Yape", "BBVA"), namesStored())
        assertNull(viewModel.state.value.editor)
    }

    @Test
    fun `a second tap that is down when the first account lands adds nothing`() {
        showAccounts()
        val chip: Offset = boundsOf("BCP").center
        val held: CompletableDeferred<Unit> = CompletableDeferred()
        accounts.heldWrite = held
        tapAt(chip)
        composeRule.onRoot().performTouchInput {
            advanceEventTime(WITHIN_A_DOUBLE_TAP_MILLIS)
            down(chip)
        }

        held.complete(Unit)
        composeRule.waitForIdle()
        composeRule.onRoot().performTouchInput { up() }
        composeRule.waitForIdle()

        assertEquals(listOf("Yape", "BCP"), namesStored())
        assertNull(viewModel.state.value.editor)
    }

    @Test
    fun `a double tap that takes a failure away adds one account`() {
        showAccounts()
        accounts.canWrite = false
        tapAt(boundsOf("BBVA").center)
        assertTrue(viewModel.state.value.suggestionAdd.hasFailed)
        accounts.canWrite = true
        val held: CompletableDeferred<Unit> = CompletableDeferred()
        accounts.heldWrite = held
        val lowInTheChip: Offset = boundsOf("Efectivo").run { Offset(center.x, bottom - 10f) }

        tapAt(lowInTheChip, afterMillis = AFTER_A_DOUBLE_TAP_MILLIS)
        tapAt(lowInTheChip)
        held.complete(Unit)
        composeRule.waitForIdle()

        assertEquals(listOf("Yape", "Efectivo"), namesStored())
    }

    @Test
    fun `a double tap whose first tap fails adds no other account`() {
        showAccounts()
        val highInTheChip: Offset = boundsOf("BBVA").run { Offset(center.x, top + 10f) }
        accounts.canWrite = false
        tapAt(highInTheChip)
        accounts.canWrite = true

        tapAt(highInTheChip)

        assertEquals(listOf("Yape"), namesStored())
        assertTrue(viewModel.state.value.suggestionAdd.hasFailed)
    }

    @Test
    fun `two chips tapped quickly on purpose add both`() {
        showAccounts()
        val held: CompletableDeferred<Unit> = CompletableDeferred()
        accounts.heldWrite = held

        tapAt(boundsOf("Plin").center)
        tapAt(boundsOf("BBVA").center)
        held.complete(Unit)
        composeRule.waitForIdle()

        assertEquals(listOf("Yape", "Plin", "BBVA"), namesStored())
    }

    @Test
    fun `two chips tapped where they were add those two at any gap`() {
        showAccounts()
        gapsMillis.forEach { gapMillis: Long ->
            openAgainOver(yape)

            tapWhereTheyWere("Plin", "BBVA", gapMillis)

            assertEquals(listOf("Yape", "Plin", "BBVA"), namesStored(), "$gapMillis ms apart")
        }
    }

    @Test
    fun `on a page that opened empty two chips tapped where they were add those two at any gap`() {
        showAccounts()
        gapsMillis.forEach { gapMillis: Long ->
            openAgainOver()

            tapWhereTheyWere("Yape", "BCP", gapMillis)

            assertEquals(listOf("Yape", "BCP"), namesStored(), "$gapMillis ms apart")
        }
    }

    @Test
    fun `a chip already added says so and cannot be pressed again`() {
        showAccounts()
        tapAt(boundsOf("BBVA").center)

        composeRule.onNodeWithContentDescription("BBVA, ya agregada").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Agregar Plin").assertIsEnabled()
        tapAt(boundsOf("BBVA").center, afterMillis = AFTER_A_DOUBLE_TAP_MILLIS)

        assertEquals(listOf("Yape", "BBVA"), namesStored())
        assertEquals(1, accounts.writesAsked)
    }

    @Test
    fun `an account just added is a row under the chips that opens its editor`() {
        showAccounts()
        tapAt(boundsOf("BBVA").center)

        val row: SemanticsNodeInteraction = composeRule.onNode(hasClickLabel("Cambiar BBVA")).performScrollTo()
        assertTrue(row.fetchSemanticsNode().boundsInRoot.top >= boundsOf("Otra").bottom, "the row is over the chips")
        composeRule.onNodeWithText("Recién agregadas").assertExists()
        row.performClick()

        assertEquals("BBVA", viewModel.state.value.editor?.stored?.name)
    }

    @Test
    fun `a failed add moves no chip, and neither does the add that takes its line away`() {
        showAccounts()
        listOf(arrayOf(cash), emptyArray()).forEach { stored: Array<Account> ->
            openAgainOver(*stored)
            val chips: List<String> = listOf("Plin", "BBVA", "Otra")
            val before: List<Rect> = chips.map(::boundsOf)

            accounts.canWrite = false
            tapAt(boundsOf("BBVA").center)
            assertEquals(before, chips.map(::boundsOf), "after the failure")
            composeRule.onNodeWithText("No se agregó. Prueba otra vez", useUnmergedTree = true).assertIsDisplayed()

            accounts.canWrite = true
            tapAt(boundsOf("BBVA").center, afterMillis = AFTER_A_DOUBLE_TAP_MILLIS)
            assertEquals(before, chips.map(::boundsOf), "after the account was added")
        }
    }

    private fun tapWhereTheyWere(first: String, second: String, gapMillis: Long) {
        val placeOfTheFirst: Offset = boundsOf(first).center
        val placeOfTheSecond: Offset = boundsOf(second).center
        tapAt(placeOfTheFirst)
        tapAt(placeOfTheSecond, afterMillis = gapMillis)
    }

    private fun openAgainOver(vararg stored: Account) {
        accounts = FakeAccounts(*stored)
        viewModel = viewModelOver(accounts)
        composeRule.waitForIdle()
    }

    private fun viewModelOver(accounts: FakeAccounts): AccountsViewModel = AccountsViewModel(
        accountRepository = accounts,
        movementCountsRepository = accounts,
        createAccount = CreateAccountUseCase(
            accounts,
            object : UniqueIdProvider {
                override val id: String get() = "new-${accounts.stored.value.size}"
            },
        ),
        updateAccount = UpdateAccountUseCase(accounts),
        deleteAccount = DeleteAccountUseCase(accounts, FakeMovements()),
    )

    private fun showAccounts() {
        composeRule.setContent {
            key(viewModel) {
                val state: AccountsUiState by viewModel.state.collectAsStateWithLifecycle()
                EmmTheme { AccountsScreen(state = state, onIntent = viewModel::onIntent, exit = HeaderExit.Back {}) }
            }
        }
        composeRule.waitForIdle()
    }

    private fun tapAt(position: Offset, afterMillis: Long = WITHIN_A_DOUBLE_TAP_MILLIS) {
        composeRule.onRoot().performTouchInput {
            advanceEventTime(afterMillis)
            click(position)
        }
        composeRule.waitForIdle()
    }

    private fun boundsOf(chip: String): Rect = composeRule
        .onNode(
            offered(chip) or hasContentDescription("$chip, ya agregada"),
        )
        .fetchSemanticsNode()
        .boundsInRoot

    private fun offered(chip: String): SemanticsMatcher = hasContentDescription("Agregar $chip", ignoreCase = true)

    private fun hasClickLabel(label: String): SemanticsMatcher = SemanticsMatcher("its press says $label") { node ->
        node.config.getOrNull(SemanticsActions.OnClick)?.label == label
    }

    private fun namesStored(): List<String> = accounts.stored.value.map(Account::name)
}
