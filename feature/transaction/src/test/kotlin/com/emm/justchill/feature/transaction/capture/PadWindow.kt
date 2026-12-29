package com.emm.justchill.feature.transaction.capture

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.then
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryOrder
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.transaction.isTextCut
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month

private const val PAD_FRAME: String = "pad frame"

internal class PadWindow(private val composeRule: ComposeContentTestRule) {

    val intents: MutableList<AddTransactionIntent> = mutableListOf()
    var width: Dp by mutableStateOf(360.dp)
    var height: Dp by mutableStateOf(568.dp)
    var keyboardHeight: Dp by mutableStateOf(0.dp)
    var fontScale: Float by mutableFloatStateOf(1f)
    var isDark: Boolean by mutableStateOf(true)
    var state: AddTransactionUiState by mutableStateOf(padWith("Comida", "Transporte", "Mercado"))

    val frame: SemanticsNode
        get() = composeRule.onNodeWithTag(PAD_FRAME).fetchSemanticsNode()

    fun show() {
        composeRule.setContent {
            DeviceConfigurationOverride(
                DeviceConfigurationOverride.ForcedSize(DpSize(width, height)) then
                    DeviceConfigurationOverride.FontScale(fontScale),
            ) {
                EmmTheme(isDark = isDark) {
                    Box(modifier = Modifier.fillMaxSize().padding(bottom = keyboardHeight).testTag(PAD_FRAME)) {
                        AddTransactionScreenContent(state = state, onIntent = { intents += it }, onClose = {})
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    fun label(text: String): SemanticsNodeInteraction = composeRule.onNodeWithText(text, useUnmergedTree = true)

    fun isCut(text: String): Boolean = label(text).isTextCut()

    fun startOf(text: String): Float {
        val label: SemanticsNode = label(text).fetchSemanticsNode()
        return label.boundsInRoot.left - chipOf(label).boundsInRoot.left
    }

    fun chipOf(label: SemanticsNode): SemanticsNode =
        generateSequence(label) { it.parent }.first { SemanticsActions.OnClick in it.config }
}

internal fun padWith(
    vararg categoryNames: String,
    typed: String = "18",
    accountName: String = "Yape",
    note: String = "",
): AddTransactionUiState = AddTransactionUiState(
    today = LocalDate(2026, Month.DECEMBER, 27),
    typed = TypedAmount(typed),
    note = note,
    catalog = PadCatalog.Loaded(
        accounts = listOf(Account(AccountId("yape"), accountName, type = AccountType.Wallet)),
        lastUsedAccountId = null,
        categoryOrders = mapOf(
            CategoryType.Spend to CategoryOrder(categoryNames.map(::spendCategory), lastSavedFirst = emptyList()),
        ),
    ),
)

private fun spendCategory(name: String): Category =
    Category(CategoryId(name), name, "food", "orange", CategoryType.Spend)
