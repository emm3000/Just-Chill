package com.emm.justchill.feature.account

import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.presentation.account.accountSuggestions
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class AccountsScreenFitTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val longest: Account =
        Account(AccountId("long"), "Tarjeta de crédito Interbank 2", AccountType.CreditCard)
    private val page: AccountsUiState = loadedWith(yape to 214, longest to 1_234, bcp to 0)
    private val failedAdd: SuggestionAddUi =
        SuggestionAddUi(hasFailed = true, failureCount = 1)

    private val everyChipAdded: SuggestionAddUi = SuggestionAddUi(tapped = accountSuggestions.toSet())
    private val everySuggested: Array<Pair<Account, Int>> = accountSuggestions
        .map { suggestion -> Account(AccountId(suggestion.name), suggestion.name, suggestion.type) to 0 }
        .toTypedArray()

    private val pages: Map<String, AccountsUiState> = mapOf(
        "list" to page,
        "list-failed-add" to page.copy(suggestionAdd = failedAdd),
        "list-just-added" to loadedWith(longest to 1_234, *everySuggested).copy(suggestionAdd = everyChipAdded),
        "empty-just-added" to loadedWith(*everySuggested).copy(suggestionAdd = everyChipAdded),
        "outdated" to page.copy(page = page.page.afterAFailedRead()),
        "outdated-retrying" to page.copy(page = page.page.whileItRetries()),
        "failed" to AccountsUiState(page = AccountsPage.Failed()),
        "failed-retrying" to AccountsUiState(page = AccountsPage.Failed(isRetrying = true)),
        "empty" to loadedWith(),
        "empty-failed-add" to loadedWith().copy(suggestionAdd = failedAdd),
        "loading" to AccountsUiState(),
    )

    private val sheets: Map<String, AccountsUiState> = mapOf(
        "new" to AccountEditorUi(),
        "new-missing" to AccountEditorUi().withProblem(AccountEditorProblem.NameMissing),
        "new-taken" to AccountEditorUi(name = "Yape").withProblem(AccountEditorProblem.NameTaken),
        "new-too-long" to AccountEditorUi(name = "Caja").withProblem(AccountEditorProblem.NameTooLong),
        "new-saving" to AccountEditorUi(name = "Caja", task = AccountEditorTask.Saving),
        "edit-with-movements" to AccountEditorUi(yape),
        "edit-longest" to AccountEditorUi(longest),
        "edit-free" to AccountEditorUi(bcp),
        "edit-deleting" to AccountEditorUi(bcp, task = AccountEditorTask.Deleting),
        "edit-write-failed" to AccountEditorUi(bcp, name = "BCP débito")
            .withProblem(AccountEditorProblem.WriteFailed("Hubo un problema guardando tu data")),
    ).mapValues { [_, editor: AccountEditorUi] -> page.copy(editor = editor) } +
        ("edit-last" to loadedWith(yape to 214).copy(editor = AccountEditorUi(yape)))

    private var drawn: Pair<AccountsUiState, Boolean> by mutableStateOf(page to true)
    private var windowWidth: Dp by mutableStateOf(360.dp)
    private var fontScale: Float by mutableFloatStateOf(1.3f)

    @Test
    fun `no text of the page is cut or broken on a small phone with large letters`() {
        assertEveryStateIsWhole(pages.filterKeys { name: String -> name != "loading" })
    }

    @Test
    fun `no text of the sheet is cut or broken on a small phone with large letters`() {
        assertEveryStateIsWhole(sheets)
    }

    @Test
    fun `the button of the sheet needs no scrolling on a small phone with large letters`() {
        render()
        sheets.forEach { [name: String, state: AccountsUiState] ->
            drawn = state to true
            composeRule.waitForIdle()
            if (state.editor?.task == AccountEditorTask.Saving) return@forEach
            val label: String = if (name.startsWith("new")) "Agregar" else "Guardar cambios"
            composeRule.onNodeWithText(label).assertIsDisplayed()
        }
    }

    @Test
    fun `a page that opened empty says it is done after the first account and moves no chip`() {
        val added: AccountsUiState =
            loadedWith(yape to 0).copy(suggestionAdd = SuggestionAddUi(tapped = accountSuggestions.toSet()))
        render()
        listOf(320.dp, 360.dp, 384.dp, 393.dp, 412.dp, 430.dp).forEach { width: Dp ->
            listOf(1f, 1.15f, 1.3f, 1.5f, 1.8f, 2f).forEach { scale: Float ->
                windowWidth = width
                fontScale = scale
                drawn = loadedWith() to true
                val before: DpRect = boundsOfOther()
                composeRule.onNodeWithText("Agrega al menos una", substring = true).assertExists()

                drawn = added to true

                assertEquals(before, boundsOfOther(), "$width wide, font scale $scale")
                composeRule.onNodeWithText("Listo, ya puedes anotar con qué pagaste.", substring = true).assertExists()
            }
        }
    }

    private fun boundsOfOther(): DpRect =
        composeRule.onNodeWithContentDescription("Agregar otra").getUnclippedBoundsInRoot()

    private fun assertEveryStateIsWhole(states: Map<String, AccountsUiState>) {
        render()
        listOf(1.3f, 2f).forEach { scale: Float ->
            fontScale = scale
            states.forEach { [name: String, state: AccountsUiState] ->
                listOf(true, false).forEach { isDark: Boolean ->
                    drawn = state to isDark
                    composeRule.waitForIdle()
                    composeRule.assertEveryTextIsWhole("$name, dark: $isDark, font scale $scale")
                }
            }
        }
    }

    private fun render() {
        composeRule.setContent {
            val [state: AccountsUiState, isDark: Boolean] = drawn
            key(drawn) {
                val largeLetters: Density = Density(LocalDensity.current.density, fontScale = fontScale)
                CompositionLocalProvider(LocalDensity provides largeLetters) {
                    EmmTheme(isDark = isDark) {
                        AccountsScreen(
                            state = state,
                            onIntent = {},
                            exit = HeaderExit.Back {},
                            modifier = Modifier.requiredWidth(windowWidth),
                        )
                    }
                }
            }
        }
    }
}
