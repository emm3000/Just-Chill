package com.emm.justchill.feature.account

import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull

private const val WITHIN_A_DOUBLE_TAP_MILLIS: Long = 60L

private const val AFTER_A_DOUBLE_TAP_MILLIS: Long = 600L

@RunWith(RobolectricTestRunner::class)
class QuickTapsOnTheChipsTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val accounts: FakeAccounts = FakeAccounts(yape)
    private val viewModel: AccountsViewModel = AccountsViewModel(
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
        assertNotNull(viewModel.state.value.suggestionAdd.failure)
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
        assertNotNull(viewModel.state.value.suggestionAdd.failure)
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

    private fun showAccounts() {
        composeRule.setContent {
            val state: AccountsUiState by viewModel.state.collectAsStateWithLifecycle()
            EmmTheme { AccountsScreen(state = state, onIntent = viewModel::onIntent, exit = HeaderExit.Back {}) }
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

    private fun boundsOf(chip: String): Rect = composeRule.onNodeWithText(chip).fetchSemanticsNode().boundsInRoot

    private fun namesStored(): List<String> = accounts.stored.value.map(Account::name)
}
