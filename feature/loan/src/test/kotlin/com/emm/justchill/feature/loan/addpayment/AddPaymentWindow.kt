package com.emm.justchill.feature.loan.addpayment

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.text.TextLayoutResult
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanWithPayments
import com.emm.justchill.core.domain.loan.LoansWithPerson
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.loan.isBroken
import com.emm.justchill.feature.loan.personloans.birthdayLunch
import com.emm.justchill.feature.loan.personloans.concertTickets
import com.emm.justchill.feature.loan.textLayout
import com.emm.justchill.feature.loan.today
import com.emm.justchill.feature.loan.words

internal class AddPaymentWindow(private val composeRule: ComposeContentTestRule) {

    val intents: MutableList<AddPaymentIntent> = mutableListOf()
    var isDark: Boolean by mutableStateOf(true)
    var state: AddPaymentUiState by mutableStateOf(addPaymentOver(concertTickets, birthdayLunch))

    fun show() {
        composeRule.setContent {
            EmmTheme(isDark = isDark) {
                AddPaymentScreenContent(state = state, onIntent = { intents += it }, onClose = {})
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

internal fun addPaymentOver(
    vararg loans: LoanWithPayments,
    typed: String = "200",
    direction: LoanDirection = LoanDirection.Lent,
): AddPaymentUiState = AddPaymentUiState(
    today = today,
    personName = "Ana Torres",
    direction = direction,
    typed = TypedAmount(typed),
    owed = OwedLoans.Loaded(LoansWithPerson("ana torres", direction, loans.map(LoanWithPayments::balance))),
)

internal fun AddPaymentUiState.running(): AddPaymentUiState =
    copy(attempt = AddPaymentAttempt.Running(checkNotNull(payment).loans))
