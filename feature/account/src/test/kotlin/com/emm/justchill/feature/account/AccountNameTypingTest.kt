package com.emm.justchill.feature.account

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyPress
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.account.CreateAccountUseCase
import com.emm.justchill.core.domain.account.DeleteAccountUseCase
import com.emm.justchill.core.domain.account.UpdateAccountUseCase
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.coroutines.CompletableDeferred
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import android.view.KeyEvent as NativeKeyEvent

private const val NOT_A_LETTER: Int = 0

private val old: Account = Account(AccountId("old"), "Cuenta de ahorros de toda la familia", AccountType.Bank)

private object CtrlZ : NativeKeyEvent(0, 0, ACTION_DOWN, KEYCODE_Z, 0, META_CTRL_ON) {

    override fun getUnicodeChar(): Int = NOT_A_LETTER
}

@RunWith(RobolectricTestRunner::class)
class AccountNameTypingTest {

    @get:Rule
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    private val accounts: FakeAccounts = FakeAccounts(yape, cash, old)
    private var viewModel: AccountsViewModel = newViewModel()

    @Test
    fun `a name is stored with its accents`() {
        open("Yape")
        name().performTextReplacement("Señora Inés")

        save()

        assertEquals("Señora Inés", stored(yape))
    }

    @Test
    fun `a name one letter too long stays as it was with its reason`() {
        open("Yape")
        name().performTextReplacement("a".repeat(30))

        name().performTextInput("a")

        composeRule.onNodeWithText("Caben 30 caracteres. Lo último no entró.", useUnmergedTree = true)
            .assertIsDisplayed()
        assertEquals("a".repeat(30), shown())
    }

    @Test
    fun `a name does not change while it is being saved`() {
        open("Yape")
        accounts.heldWrite = CompletableDeferred()
        name().performTextReplacement("Yape personal")
        save()

        name().performTextInput(" y de Ana")

        assertEquals("Yape personal", shown())
    }

    @Test
    fun `a longer name brought back by undo is the one stored`() {
        open(old.name)
        name().performTextReplacement("Ahorros")
        undo()
        assertEquals(old.name, shown())
        chooseCard()

        save()

        assertEquals(old.copy(type = AccountType.CreditCard), accounts.stored.value.last())
    }

    @Test
    fun `an undo during a save that fails is what the next save stores`() {
        open("Yape")
        name().performTextReplacement("Banco")
        val held: CompletableDeferred<Unit> = holdAWriteThatFails()
        save()
        undo()
        held.complete(Unit)
        letWritesPass()
        assertEquals("Yape", shown())
        chooseCard()

        save()

        assertEquals("Yape", stored(yape))
    }

    @Test
    fun `a letter in the frame in which a save fails is stored only if it is shown`() {
        open("Yape")
        name().performTextReplacement("Yape Ana")
        val typeAnS: () -> Boolean = typing("s")
        val held: CompletableDeferred<Unit> = holdAWriteThatFails()
        save()

        composeRule.runOnUiThread {
            held.complete(Unit)
            assertEquals(AccountEditorTask.None, viewModel.state.value.editor?.task)
            typeAnS()
        }
        letWritesPass()
        val shown: String = shown()
        save()

        assertEquals(shown, stored(yape))
    }

    @Test
    fun `a letter typed in the frame of the save is stored`() {
        open("Yape")
        name().performTextReplacement("Yape An")

        typeAndSaveInOneFrame("a")

        assertEquals("Yape Ana", stored(yape))
    }

    @Test
    fun `a save in the frame of the last letter still says why it was refused`() {
        open("Yape")
        name().performTextReplacement("Efectiv")

        typeAndSaveInOneFrame("o")

        assertEquals(AccountEditorProblem.NameTaken, viewModel.state.value.editor?.problem)
    }

    @Test
    fun `a name being typed comes back with its cursor after a recreation`() {
        open("Yape")
        name().performTextReplacement("Yape de Ana")
        name().performTextInputSelection(TextRange(4))

        recreate()

        assertEquals("Yape de Ana", shown())
        assertEquals(TextRange(4), cursor())
    }

    @Test
    fun `a name that came back after a recreation is stored as it is shown`() {
        open("Yape")
        name().performTextReplacement("Yape de Ana")
        composeRule.waitForIdle()
        recreate()
        val shown: String = shown()

        save()

        assertEquals("Yape de Ana", shown)
        assertEquals(shown, stored(yape))
    }

    @Test
    fun `the cursor of one account is not left on another after the process ends`() {
        open("Yape")
        name().performTextInputSelection(TextRange(1))
        endTheProcess()

        open("Efectivo")

        assertEquals(TextRange("Efectivo".length), cursor())
    }

    @Test
    fun `an account opened after the process ends is stored as it is shown`() {
        open("Yape")
        name().performTextReplacement("Banco")
        endTheProcess()
        open("Yape")
        assertEquals("Yape", shown())
        chooseCard()

        save()

        assertEquals("Yape", stored(yape))
    }

    private fun newViewModel(): AccountsViewModel = AccountsViewModel(
        accountRepository = accounts,
        movementCountsRepository = accounts,
        createAccount = CreateAccountUseCase(
            accounts,
            object : UniqueIdProvider {
                override val id: String = "new"
            },
        ),
        updateAccount = UpdateAccountUseCase(accounts),
        deleteAccount = DeleteAccountUseCase(accounts, FakeMovements()),
    )

    private fun open(accountName: String) {
        showAccounts()
        composeRule.onNodeWithText(accountName).performClick()
        composeRule.waitForIdle()
    }

    private fun showAccounts() {
        composeRule.activityRule.scenario.onActivity { activity: ComponentActivity ->
            activity.setContent {
                val state: AccountsUiState by viewModel.state.collectAsStateWithLifecycle()
                EmmTheme { AccountsScreen(state = state, onIntent = viewModel::onIntent, exit = HeaderExit.Back {}) }
            }
        }
        composeRule.waitForIdle()
    }

    private fun recreate() {
        composeRule.activityRule.scenario.recreate()
        showAccounts()
    }

    private fun endTheProcess() {
        viewModel = newViewModel()
        composeRule.activityRule.scenario.recreate()
    }

    private fun save() {
        composeRule.onNodeWithText("Guardar cambios").performClick()
        composeRule.waitForIdle()
    }

    private fun typeAndSaveInOneFrame(letter: String) {
        val typeIt: () -> Boolean = typing(letter)
        val saveAction: () -> Boolean = checkNotNull(
            composeRule.onNodeWithText("Guardar cambios").fetchSemanticsNode().config[SemanticsActions.OnClick].action,
        )
        composeRule.runOnUiThread {
            check(typeIt())
            check(saveAction())
        }
        composeRule.waitForIdle()
    }

    private fun holdAWriteThatFails(): CompletableDeferred<Unit> {
        val held: CompletableDeferred<Unit> = CompletableDeferred()
        accounts.canWrite = false
        accounts.heldWrite = held
        return held
    }

    private fun letWritesPass() {
        composeRule.waitForIdle()
        accounts.canWrite = true
        accounts.heldWrite = null
    }

    private fun chooseCard() {
        composeRule.onNodeWithText("Tarjeta").performClick()
        composeRule.waitForIdle()
    }

    private fun undo() {
        name().performClick()
        name().performKeyPress(KeyEvent(CtrlZ))
        composeRule.waitForIdle()
    }

    private fun typing(letter: String): () -> Boolean {
        val insert: (AnnotatedString) -> Boolean = checkNotNull(
            name().fetchSemanticsNode().config[SemanticsActions.InsertTextAtCursor].action,
        )
        return { insert(AnnotatedString(letter)) }
    }

    private fun stored(account: Account): String? =
        accounts.stored.value.find { live: Account -> live.accountId == account.accountId }?.name

    private fun name(): SemanticsNodeInteraction = composeRule.onNode(hasSetTextAction())

    private fun shown(): String = name().fetchSemanticsNode().config[SemanticsProperties.EditableText].text

    private fun cursor(): TextRange = name().fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange]
}
