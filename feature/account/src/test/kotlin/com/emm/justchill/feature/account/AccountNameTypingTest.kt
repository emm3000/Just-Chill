package com.emm.justchill.feature.account

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.CreateAccountUseCase
import com.emm.justchill.core.domain.account.DeleteAccountUseCase
import com.emm.justchill.core.domain.account.UpdateAccountUseCase
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.coroutines.CompletableDeferred
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class AccountNameTypingTest {

    @get:Rule
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    private val accounts: FakeAccounts = FakeAccounts(yape, cash)
    private val viewModel: AccountsViewModel = AccountsViewModel(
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

    @Before
    fun `open Yape`() {
        showAccounts()
        composeRule.onNodeWithText("Yape").performClick()
    }

    @Test
    fun `a name is stored with its accents`() {
        name().performTextReplacement("Señora Inés")

        composeRule.onNodeWithText("Guardar cambios").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("Señora Inés", "Efectivo"), accounts.stored.value.map(Account::name))
    }

    @Test
    fun `a name one letter too long stays as it was with its reason`() {
        name().performTextReplacement("a".repeat(30))

        name().performTextInput("a")

        composeRule.onNodeWithText("Caben 30 caracteres. Lo último no entró.", useUnmergedTree = true)
            .assertIsDisplayed()
        assertEquals("a".repeat(30), shown())
        assertEquals("a".repeat(30), viewModel.state.value.editor?.name)
    }

    @Test
    fun `a name does not change while it is being saved`() {
        accounts.heldWrite = CompletableDeferred()
        name().performTextReplacement("Yape personal")
        composeRule.onNodeWithText("Guardar cambios").performClick()

        name().performTextInput(" y de Ana")

        assertEquals("Yape personal", shown())
    }

    @Test
    fun `a name being typed comes back with its cursor after a recreation`() {
        name().performTextReplacement("Yape de Ana")
        name().performTextInputSelection(TextRange(4))

        composeRule.activityRule.scenario.recreate()
        showAccounts()

        assertEquals("Yape de Ana", shown())
        assertEquals(TextRange(4), name().fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange])
    }

    private fun showAccounts() {
        composeRule.activityRule.scenario.onActivity { activity: ComponentActivity ->
            activity.setContent {
                val state: AccountsUiState by viewModel.state.collectAsStateWithLifecycle()
                EmmTheme { AccountsScreen(state = state, onIntent = viewModel::onIntent, exit = null) }
            }
        }
        composeRule.waitForIdle()
    }

    private fun name(): SemanticsNodeInteraction = composeRule.onNode(hasSetTextAction())

    private fun shown(): String = name().fetchSemanticsNode().config[SemanticsProperties.EditableText].text
}
