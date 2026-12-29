package com.emm.justchill.shell

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.cash.sqldelight.db.SqlDriver
import com.emm.justchill.core.inMemorySqliteDriver
import com.emm.justchill.core.ledger.LedgerWrites
import com.emm.justchill.core.ui.navigation.TabBackStacks
import com.emm.justchill.core.ui.navigation.rememberTabBackStacks
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.account.AccountsRoute
import com.emm.justchill.feature.transaction.AddTransactionRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.TimeSource

private const val SAVED: String = "Guardaste S/ 18.00 en Comida"

@RunWith(RobolectricTestRunner::class)
class UndoableMessageTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val scope = CoroutineScope(Dispatchers.Main.immediate)
    private val driver: SqlDriver = inMemorySqliteDriver()
    private var holder: UndoNoticeHolder = newHolder()
    private lateinit var tabStacks: TabBackStacks
    private lateinit var messages: HostMessages
    private var undone: Int = 0

    @After
    fun tearDown() {
        scope.cancel()
        driver.close()
    }

    @Test
    fun `an undoable message carries its undo to the button`() {
        openHost()
        sendFromThePad()

        composeRule.onNodeWithText("Deshacer").performClick()

        composeRule.runOnIdle { assertEquals(1, undone) }
    }

    @Test
    fun `a message sent from the pad stays up when that pad closes`() {
        openHost()
        sendFromThePad()

        composeRule.runOnIdle { tabStacks.currentStack.removeAt(1) }

        composeRule.onNodeWithText(SAVED).assertIsDisplayed()
    }

    @Test
    fun `a message sent from the pad ends when a pad opens again`() {
        openHost()
        sendFromThePad()
        composeRule.runOnIdle { tabStacks.currentStack.removeAt(1) }
        composeRule.onNodeWithText(SAVED).assertIsDisplayed()

        composeRule.runOnIdle { tabStacks.currentStack.add(AddTransactionRoute()) }

        composeRule.onNodeWithText(SAVED).assertDoesNotExist()
    }

    @Test
    fun `a message is not restored after the process ends`() {
        val process = StateRestorationTester(composeRule)
        process.setContent { Host() }
        composeRule.runOnIdle { tabStacks.currentStack.add(AccountsRoute) }
        composeRule.runOnIdle { messages.showUndoable(SAVED, pageAfterUndo = null) { undone++ } }
        composeRule.onNodeWithText(SAVED).assertIsDisplayed()

        holder = newHolder()
        process.emulateSavedInstanceStateRestore()

        composeRule.runOnIdle { assertEquals(AccountsRoute, tabStacks.currentRoute) }
        composeRule.onNodeWithText(SAVED).assertDoesNotExist()
    }

    private fun newHolder(): UndoNoticeHolder = UndoNoticeHolder(scope, TimeSource.Monotonic, LedgerWrites(driver))

    private fun sendFromThePad() {
        composeRule.runOnIdle { tabStacks.currentStack.add(AddTransactionRoute()) }
        composeRule.runOnIdle { messages.showUndoable(SAVED, pageAfterUndo = null) { undone++ } }
        composeRule.onNodeWithText(SAVED).assertIsDisplayed()
    }

    private fun openHost() {
        composeRule.setContent { Host() }
    }

    @Composable
    private fun Host() {
        EmmTheme {
            tabStacks = rememberTabBackStacks(home = HOME_ROUTE, tabs = TAB_ROUTES, firstRoute = HOME_ROUTE)
            messages = rememberHostMessages(remember { SnackbarHostState() }, tabStacks, holder)
            UndoNoticeHost(holder)
        }
    }
}
