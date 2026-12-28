package com.emm.justchill.feature.transaction.edit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithText
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.presentation.category.toSelectable
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.transaction.NewCategoryRequest
import com.emm.justchill.feature.transaction.capture.bcp
import com.emm.justchill.feature.transaction.capture.food
import com.emm.justchill.feature.transaction.capture.salary
import com.emm.justchill.feature.transaction.capture.transport
import com.emm.justchill.feature.transaction.capture.yape
import com.emm.justchill.feature.transaction.list.isTextCut
import kotlinx.datetime.LocalDate
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val WINDOW_DP: Float = 640f
private const val TARGET_DP: Float = 48f

internal fun lunchPage(
    movement: Transaction = lunch,
    categories: List<Category> = listOf(food, transport, salary),
): EditTransactionPage.Editing = EditTransactionPage.Editing(
    stored = movement,
    accounts = listOf(yape, bcp),
    categories = categories.map(Category::toSelectable),
)

internal class EditorWindow(private val composeRule: ComposeContentTestRule) {

    val intents: MutableList<EditTransactionIntent> = mutableListOf()
    val requests: MutableList<NewCategoryRequest> = mutableListOf()
    var splits: Int = 0
        private set
    var accountPages: Int = 0
        private set
    var page: EditTransactionPage by mutableStateOf(lunchPage())
    private var isDark: Boolean by mutableStateOf(true)

    fun show(shown: EditTransactionPage = page) {
        page = shown
        composeRule.setContent {
            EmmTheme(isDark = isDark) {
                EditTransactionScreen(
                    state = EditTransactionUiState(today = LocalDate.parse("2026-12-27"), page = page),
                    onIntent = { intents += it },
                    onSplit = { splits++ },
                    onAddNewCategory = { request -> requests.add(request) },
                    onAddNewAccount = {
                        accountPages++
                        true
                    },
                )
            }
        }
        composeRule.waitForIdle()
    }

    fun inBothThemes(check: () -> Unit) {
        listOf(true, false).forEach { dark: Boolean ->
            isDark = dark
            composeRule.waitForIdle()
            check()
        }
    }

    fun assertWhole(text: String) {
        val node: SemanticsNodeInteraction = composeRule.onNodeWithText(text, useUnmergedTree = true)
        node.assertIsDisplayed()
        assertFalse(node.isTextCut(), "$text is cut, dark is $isDark")
    }

    fun assertIsATarget(name: String, control: SemanticsNodeInteraction) {
        val node: SemanticsNode = control.fetchSemanticsNode()
        val density: Float = composeRule.density.density
        val height: Float = node.boundsInRoot.height / density
        val bottom: Float = node.boundsInRoot.bottom / density
        assertTrue(height >= TARGET_DP, "$name shows $height dp, dark is $isDark")
        assertTrue(bottom <= WINDOW_DP, "$name ends at $bottom, dark is $isDark")
    }
}
