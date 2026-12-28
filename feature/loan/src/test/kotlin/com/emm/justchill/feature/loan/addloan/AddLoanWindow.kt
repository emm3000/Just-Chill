package com.emm.justchill.feature.loan.addloan

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.text.TextLayoutResult
import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.loan.isBroken
import com.emm.justchill.feature.loan.loans.open
import com.emm.justchill.feature.loan.textLayout
import com.emm.justchill.feature.loan.today
import com.emm.justchill.feature.loan.words

internal class AddLoanWindow(private val composeRule: ComposeContentTestRule) {

    val intents: MutableList<AddLoanIntent> = mutableListOf()
    var isDark: Boolean by mutableStateOf(true)
    var state: AddLoanUiState by mutableStateOf(addLoanWith("Ana Torres", "Luis"))

    fun show() {
        composeRule.setContent {
            EmmTheme(isDark = isDark) {
                AddLoanScreenContent(state = state, onIntent = { intents += it }, onClose = {})
            }
        }
        composeRule.waitForIdle()
    }

    fun texts(): List<String> = layouts().map { it.words() }

    fun brokenTexts(): List<String> = layouts().filter { it.isBroken() }.map { it.words() }

    private fun layouts(): List<TextLayoutResult> = composeRule
        .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
        .fetchSemanticsNodes()
        .map { node -> node.textLayout() }
}

internal fun addLoanWith(vararg names: String, typed: String = "50"): AddLoanUiState = AddLoanUiState(
    today = today,
    typed = TypedAmount(typed),
    knownPeople = KnownPeople.Loaded(names.map(::owing)),
)

private fun owing(name: String): DirectedPersonBalance = open(name, LoanDirection.Lent, cents = 1_000L)
