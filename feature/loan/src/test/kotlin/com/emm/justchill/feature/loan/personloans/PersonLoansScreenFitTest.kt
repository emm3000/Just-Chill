package com.emm.justchill.feature.loan.personloans

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performScrollToNode
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanWithPayments
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.loan.FailedRead
import com.emm.justchill.feature.loan.isBroken
import com.emm.justchill.feature.loan.textLayout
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
class PersonLoansScreenFitTest(private val theme: String, private val isDark: Boolean) {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val lastYear: LocalDate = LocalDate(2025, Month.NOVEMBER, 22)

    @Test
    fun `every word is whole when they owe`() {
        assertWholeToTheEnd(personState(concertTickets, birthdayLunch, airportTaxi), last = "Entradas al concierto")
    }

    @Test
    fun `every word is whole when the reader owes`() {
        assertWholeToTheEnd(
            personState(concertTickets, airportTaxi, direction = LoanDirection.Borrowed),
            last = "Taxi al aeropuerto",
        )
    }

    @Test
    fun `every word is whole when both ways are settled`() {
        val paidBack: LoanWithPayments =
            borrowed("back", 4_000L, november(1), payments = listOf(4_000L to november(3)))

        assertWholeToTheEnd(personState(paidSneakers, paidBack), last = "Zapatillas")
    }

    @Test
    fun `every word is whole beside the largest amounts of another year`() {
        val largest: LoanWithPayments = lent(
            id = "largest",
            cents = LARGEST_CENTS,
            on = lastYear,
            note = "Remodelación",
            payments = listOf(LARGEST_CENTS / 2 to lastYear),
        )
        val other: LoanWithPayments = lent("other", LARGEST_CENTS, lastYear)

        assertWholeToTheEnd(
            personState(largest, other, borrowed("back", LARGEST_CENTS, lastYear)),
            last = "Remodelación",
        )
    }

    @Test
    fun `the longest name of a debt is whole in its payment`() {
        val note: String = "Departamento ".repeat(9).trim()
        val named: LoanWithPayments =
            lent("named", 9_000L, december(2), note = note, payments = listOf(100L to lastYear))
        render(personState(named, birthdayLunch))
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Te pagó"))

        assertEquals(listOf(note), brokenTexts().distinct(), theme)
    }

    @Test
    fun `every word of a long name is whole`() {
        render(personState(concertTickets).copy(personName = "María Fernanda Rodríguez Quispe de la Cruz"))

        assertNoTextIsCut()
    }

    @Test
    fun `every word of an outdated page is whole`() {
        assertWholeToTheEnd(
            personState(concertTickets, failedRead = FailedRead.Stopped),
            last = "Entradas al concierto",
        )
    }

    @Test
    fun `every word is whole when no debt is left`() {
        render(personState())

        assertNoTextIsCut()
    }

    @Test
    fun `every word is whole when only the other direction is left`() {
        assertWholeToTheEnd(personState(airportTaxi), last = "Le debes")
    }

    @Test
    fun `every word of an unreadable page is whole`() {
        render(personState(failedRead = FailedRead.Stopped).copy(loans = null))

        assertNoTextIsCut()
    }

    private fun assertWholeToTheEnd(state: PersonLoansUiState, last: String) {
        render(state)
        assertNoTextIsCut()

        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(last))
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

    private fun render(state: PersonLoansUiState) {
        composeRule.setContent {
            EmmTheme(isDark = isDark) { PersonLoansScreen(state = state, onIntent = {}, onBack = {}) }
        }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes(): List<Array<Any>> = listOf(arrayOf("Oscuro", true), arrayOf("Claro", false))
    }
}
