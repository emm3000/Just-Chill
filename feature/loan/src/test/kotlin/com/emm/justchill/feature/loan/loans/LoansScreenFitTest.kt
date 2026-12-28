package com.emm.justchill.feature.loan.loans

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performScrollToNode
import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.loan.FailedRead
import com.emm.justchill.feature.loan.isBroken
import com.emm.justchill.feature.loan.textLayout
import com.emm.justchill.feature.loan.today
import com.emm.justchill.feature.loan.words
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals

private const val LARGEST_CENTS: Long = 999_999_999L

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi", fontScale = 1.3f)
class LoansScreenFitTest(private val theme: String, private val isDark: Boolean) {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val lastYear: LocalDate = LocalDate(2025, Month.NOVEMBER, 22)

    @Test
    fun `every word of a common page is whole`() {
        assertWholeWithPeople(lentToAna, lentToLuis, borrowedFromRosa, settledByJuan)
    }

    @Test
    fun `a date of another year is whole beside the largest amounts`() {
        assertWholeWithPeople(
            open("Ana Torres", LoanDirection.Lent, cents = LARGEST_CENTS, since = lastYear),
            open("Rosa", LoanDirection.Borrowed, cents = LARGEST_CENTS, since = lastYear),
            settled("Maximiliano Huamán Quispe", LoanDirection.Borrowed, lastPaidOn = lastYear),
        )
    }

    @Test
    fun `only a long name gives way beside the largest amount`() {
        val longName: String = "María Fernanda Rodríguez"
        val balance: DirectedPersonBalance =
            open(longName, LoanDirection.Lent, cents = LARGEST_CENTS, since = lastYear)
        render(LoansUiState(today = today, balances = listOf(balance)))

        assertEquals(listOf(longName), brokenTexts(), theme)
    }

    @Test
    fun `every word is whole when everybody is settled`() {
        assertWholeWithPeople(settledByJuan)
    }

    @Test
    fun `every word of an outdated page is whole`() {
        render(LoansUiState(today = today, balances = listOf(lentToAna), failedRead = FailedRead.Stopped))

        assertNoTextIsCut()
    }

    @Test
    fun `every word of an empty page is whole`() {
        render(LoansUiState(today = today, balances = emptyList()))

        assertNoTextIsCut()
    }

    @Test
    fun `every word of an unreadable page is whole`() {
        render(LoansUiState(today = today, failedRead = FailedRead.Stopped))

        assertNoTextIsCut()
    }

    private fun assertWholeWithPeople(vararg balances: DirectedPersonBalance) {
        render(LoansUiState(today = today, balances = balances.toList()))
        assertNoTextIsCut()

        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(balances.last().personName))
        assertNoTextIsCut()
    }

    private fun assertNoTextIsCut() {
        assertEquals(emptyList(), brokenTexts(), theme)
    }

    private fun brokenTexts(): List<String> = composeRule
        .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
        .fetchSemanticsNodes()
        .map { node -> node.textLayout() }
        .filter { layout -> layout.isBroken() }
        .map { layout -> layout.words() }

    private fun render(state: LoansUiState) {
        composeRule.setContent {
            EmmTheme(isDark = isDark) { LoansScreen(state = state, onIntent = {}, onBack = {}) }
        }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes(): List<Array<Any>> = listOf(arrayOf("Oscuro", true), arrayOf("Claro", false))
    }
}
