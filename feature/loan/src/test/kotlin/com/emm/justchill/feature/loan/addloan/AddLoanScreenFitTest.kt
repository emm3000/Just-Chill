package com.emm.justchill.feature.loan.addloan

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.feature.loan.TypedInterest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val LARGEST_AMOUNT: String = "9999999.99"
private const val CONTROLS_WITHOUT_PEOPLE: Int = 19
private const val PEOPLE_IN_THREE_ROWS: Int = 5

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi", fontScale = 1.3f)
class AddLoanScreenFitTest(private val theme: String, private val isDark: Boolean) {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val window: AddLoanWindow = AddLoanWindow(composeRule)

    private val fullPad: AddLoanUiState =
        addLoanWith("Ana Torres", "Maximiliano", "Luis", "Rosa Huamán", "Juan", "Beto", typed = LARGEST_AMOUNT)

    @Before
    fun chooseTheTheme() {
        window.isDark = isDark
    }

    @Test
    fun `every word of the pad is whole in every state`() {
        window.state = fullPad
        window.show()

        padStates().forEach { state: AddLoanUiState ->
            LoanDirection.entries.forEach { direction: LoanDirection ->
                window.state = state.copy(direction = direction)
                composeRule.waitForIdle()

                assertEquals(emptyList(), window.brokenTexts(), "$theme, $direction, ${state.prompt}")
                assertEveryControlIsInside("$direction, ${state.prompt}")
            }
        }
    }

    @Test
    fun `every word is whole beside the longest day and interest`() {
        window.state = fullPad.copy(
            date = LocalDate(2026, Month.NOVEMBER, 22),
            interest = TypedInterest("99.99"),
        )
        window.show()

        assertTrue(window.texts().containsAll(listOf("22 nov", "Nota", "99.99%")))
        assertEquals(emptyList(), window.brokenTexts(), theme)
    }

    @Test
    fun `only a long note gives way`() {
        val note: String = "Entradas al concierto del sábado"
        window.state = fullPad.copy(note = note)
        window.show()

        assertEquals(listOf(note), window.brokenTexts(), theme)
    }

    @Test
    fun `nothing is cut on a pad without the known people`() {
        window.state = fullPad.copy(knownPeople = KnownPeople.Unread(isRetrying = false))
        window.show()

        statesWithoutKnownPeople().forEach { state: AddLoanUiState ->
            window.state = state
            composeRule.waitForIdle()

            assertEquals(emptyList(), window.brokenTexts(), "$theme, ${state.prompt}")
            assertTrue("Reintentar" in window.texts(), "$theme, ${state.prompt}")
            assertEveryControlIsInside("${state.prompt}")
        }
    }

    @Test
    fun `every word of the sheets is whole in every state`() {
        window.state = fullPad
        window.show()

        sheetStates().forEach { state: AddLoanUiState ->
            window.state = state
            composeRule.waitForIdle()

            val sheetButton: String = if (state.openSheet == AddLoanSheet.OtherPerson) "Guardar" else "Listo"
            assertTrue(window.texts().any { it.startsWith(sheetButton) }, "${state.openSheet} was not measured")
            assertEquals(emptyList(), window.brokenTexts(), "$theme, ${state.openSheet}, ${state.attempt}")
        }
    }

    @Test
    fun `a chip does not move when a tap finds no amount`() {
        window.state = addLoanWith("Ana Torres", "Luis", typed = "")
        window.show()
        val before: Rect = boundsOf("Luis")

        window.state = window.state.copy(attempt = AddLoanAttempt.AmountMissing, attemptCount = 1)
        composeRule.waitForIdle()

        assertEquals(before, boundsOf("Luis"))
    }

    private fun padStates(): List<AddLoanUiState> = listOf(
        fullPad,
        fullPad.copy(takenBack = TakenBackPersonAndHour(personName = "Ana Torres", time = LocalTime(12, 0))),
        fullPad.copy(attempt = AddLoanAttempt.Failed),
        fullPad.copy(attempt = AddLoanAttempt.AlreadyNoted(canNoteAnother = true)),
        fullPad.copy(attempt = AddLoanAttempt.Running),
        addLoanWith("Ana Torres", typed = "").copy(attempt = AddLoanAttempt.AmountMissing),
        addLoanWith(typed = ""),
    )

    private fun statesWithoutKnownPeople(): List<AddLoanUiState> = listOf(false, true).flatMap { isRetrying: Boolean ->
        padStates().map { state: AddLoanUiState ->
            state.copy(knownPeople = KnownPeople.Unread(isRetrying = isRetrying))
        }
    }

    private fun sheetStates(): List<AddLoanUiState> = listOf(
        fullPad.copy(openSheet = AddLoanSheet.OtherPerson),
        fullPad.copy(openSheet = AddLoanSheet.OtherPerson, direction = LoanDirection.Borrowed),
        fullPad.copy(
            openSheet = AddLoanSheet.OtherPerson,
            otherPersonName = "Beto",
            attempt = AddLoanAttempt.Failed,
        ),
        fullPad.copy(
            openSheet = AddLoanSheet.OtherPerson,
            otherPersonName = "Beto",
            attempt = AddLoanAttempt.AlreadyNoted(canNoteAnother = true),
        ),
        fullPad.copy(
            openSheet = AddLoanSheet.OtherPerson,
            otherPersonName = "Tú",
            attempt = AddLoanAttempt.NamedTheReader,
        ),
        fullPad.copy(
            openSheet = AddLoanSheet.OtherPerson,
            attempt = AddLoanAttempt.AlreadyNoted(canNoteAnother = false),
        ),
        fullPad.copy(openSheet = AddLoanSheet.Interest),
        fullPad.copy(openSheet = AddLoanSheet.Interest, interest = TypedInterest("100").refusing("1000")),
    )

    private fun boundsOf(name: String): Rect = composeRule.onNodeWithText(name).fetchSemanticsNode().boundsInRoot

    private fun assertEveryControlIsInside(where: String) {
        val controls: List<SemanticsNode> = composeRule.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        val fewest: Int = CONTROLS_WITHOUT_PEOPLE + minOf(window.state.people.size, PEOPLE_IN_THREE_ROWS)
        assertTrue(controls.size >= fewest, "only ${controls.size} controls were found, $where")
        controls.forEach { control: SemanticsNode ->
            assertEquals(control.size.height, control.boundsInRoot.height.toInt(), "${control.config} is cut, $where")
            assertEquals(control.size.width, control.boundsInRoot.width.toInt(), "${control.config} is cut, $where")
        }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes(): List<Array<Any>> = listOf(arrayOf("Oscuro", true), arrayOf("Claro", false))
    }
}
