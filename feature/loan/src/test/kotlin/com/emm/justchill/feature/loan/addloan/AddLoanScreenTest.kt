package com.emm.justchill.feature.loan.addloan

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.presentation.amount.KeypadKey
import com.emm.justchill.feature.loan.TypedInterest
import com.emm.justchill.feature.loan.loans.lentToAna
import kotlinx.datetime.LocalTime
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowDialog
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class AddLoanScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val window: AddLoanWindow = AddLoanWindow(composeRule)

    private val takenBackFromLuis: TakenBackPersonAndHour = TakenBackPersonAndHour(
        personName = "Luis",
        time = LocalTime(12, 0),
    )

    private val isLiveRegion: SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)

    @Test
    fun `a chip says the whole debt before it is pressed`() {
        window.show()

        composeRule.onNodeWithContentDescription("Guardar S/\u00A050.00 que le prestaste a Luis").performClick()

        assertEquals(listOf<AddLoanIntent>(AddLoanIntent.OnPersonPicked("Luis")), window.intents)
    }

    @Test
    fun `a chip says who lent when the money came in`() {
        window.state = window.state.copy(direction = LoanDirection.Borrowed)
        window.show()

        composeRule.onNodeWithContentDescription("Guardar S/\u00A050.00 que te prestó Luis").assertIsDisplayed()
        composeRule.onNodeWithText("Me prestaron").assertIsSelected()
    }

    @Test
    fun `without an amount a chip promises no save but can be pressed`() {
        window.state = addLoanWith("Luis", typed = "")
        window.show()

        composeRule.onNodeWithText("Luis").performClick()

        composeRule.onNode(hasContentDescription("Guardar", substring = true)).assertDoesNotExist()
        assertEquals(listOf<AddLoanIntent>(AddLoanIntent.OnPersonPicked("Luis")), window.intents)
    }

    @Test
    fun `the other direction is one tap away`() {
        window.show()

        composeRule.onNodeWithText("Me prestaron").performClick()

        assertEquals(listOf<AddLoanIntent>(AddLoanIntent.OnDirectionChange(LoanDirection.Borrowed)), window.intents)
    }

    @Test
    fun `each question names who gave the money`() {
        window.show()
        val questions: Map<LoanDirection, List<String>> = mapOf(
            LoanDirection.Lent to
                listOf("¿A quién? Toca y queda guardado", "Ya no está guardado. ¿A quién fue?"),
            LoanDirection.Borrowed to
                listOf("¿Quién te prestó? Toca y queda guardado", "Ya no está guardado. ¿Quién te prestó?"),
        )

        questions.forEach { (direction: LoanDirection, words: List<String>) ->
            val shown: List<String> = listOf(null, takenBackFromLuis).map { takenBack: TakenBackPersonAndHour? ->
                window.state = window.state.copy(direction = direction, takenBack = takenBack)
                composeRule.waitForIdle()
                window.texts().single { text: String -> "¿" in text }
            }
            assertEquals(words, shown)
        }
    }

    @Test
    fun `the amount that is missing is read aloud`() {
        window.state = addLoanWith("Luis", typed = "").copy(attempt = AddLoanAttempt.AmountMissing, attemptCount = 1)
        window.show()

        composeRule.onNode(hasContentDescription("¿Cuánto fue?") and isLiveRegion).assertIsDisplayed()
    }

    @Test
    fun `the amount nobody tapped for is asked in silence`() {
        window.state = addLoanWith("Luis", typed = "")
        window.show()

        composeRule.onNodeWithContentDescription("¿Cuánto fue?").assertIsDisplayed()
        composeRule.onNode(hasContentDescription("¿Cuánto fue?") and isLiveRegion).assertDoesNotExist()
    }

    @Test
    fun `a failed save is read aloud`() {
        window.state = window.state.copy(attempt = AddLoanAttempt.Failed, attemptCount = 1)
        window.show()

        composeRule.onNode(hasContentDescription("No se guardó. Toca a la persona otra vez") and isLiveRegion)
            .assertIsDisplayed()
    }

    @Test
    fun `no key takes a press while the debt is saved`() {
        window.show()
        composeRule.onNodeWithContentDescription("5").assertIsEnabled()

        window.state = window.state.copy(attempt = AddLoanAttempt.Running)

        composeRule.onNodeWithContentDescription("5").assertIsNotEnabled()
    }

    @Test
    fun `with nobody known the way to name somebody stays`() {
        window.state = addLoanWith()
        window.show()

        composeRule.onNodeWithText("Otra persona").performClick()

        assertEquals(
            listOf<AddLoanIntent>(AddLoanIntent.OnSheetRequested(AddLoanSheet.OtherPerson)),
            window.intents,
        )
    }

    @Test
    fun `people that cannot be read offer to read them again`() {
        window.state = window.state.copy(knownPeople = KnownPeople.Unread(isRetrying = false))
        window.show()

        composeRule.onNode(hasContentDescription("No pudimos leer con quién tienes deudas") and isLiveRegion)
            .assertIsDisplayed()
        composeRule.onNodeWithText("Reintentar").performClick()

        assertEquals(listOf<AddLoanIntent>(AddLoanIntent.OnRetryClicked), window.intents)
    }

    @Test
    fun `without the known people the pad still takes an amount and a name`() {
        window.state = window.state.copy(knownPeople = KnownPeople.Unread(isRetrying = false))
        window.show()

        composeRule.onNodeWithContentDescription("5").performClick()
        composeRule.onNodeWithText("Otra persona").performClick()

        assertEquals(
            listOf(
                AddLoanIntent.OnKeyPressed(KeypadKey.Digit(5)),
                AddLoanIntent.OnSheetRequested(AddLoanSheet.OtherPerson),
            ),
            window.intents.toList(),
        )
    }

    @Test
    fun `the people being read again take no second press`() {
        window.state = window.state.copy(knownPeople = KnownPeople.Unread(isRetrying = true))
        window.show()

        composeRule.onNodeWithText("Reintentar").assertIsNotEnabled()
        composeRule.onNodeWithText("Otra persona").assertIsEnabled()
    }

    @Test
    fun `each option says what it holds`() {
        window.state = window.state.copy(note = "Entradas", interest = TypedInterest("7.5"))
        window.show()

        listOf("Cuándo: hoy", "Nota: Entradas", "Interés: 7.50%").forEach { spoken: String ->
            composeRule.onNodeWithContentDescription(spoken).assertIsDisplayed()
        }
    }

    @Test
    fun `each empty option opens its sheet`() {
        window.show()

        listOf("Cuándo: hoy", "Agregar una nota", "Agregar interés").forEach { spoken: String ->
            composeRule.onNodeWithContentDescription(spoken).performClick()
        }

        val sheets: List<AddLoanSheet> = listOf(AddLoanSheet.Day, AddLoanSheet.Note, AddLoanSheet.Interest)
        assertEquals(sheets.map(AddLoanIntent::OnSheetRequested), window.intents.toList())
    }

    @Test
    fun `the sheet of another person asks who by direction`() {
        window.state = window.state.copy(openSheet = AddLoanSheet.OtherPerson)
        window.show()
        composeRule.onNodeWithText("¿A quién le prestaste?").assertIsDisplayed()

        window.state = window.state.copy(direction = LoanDirection.Borrowed)

        composeRule.onNodeWithText("¿Quién te prestó?").assertIsDisplayed()
    }

    @Test
    fun `the sheet of another person saves only with a name`() {
        window.state = window.state.copy(openSheet = AddLoanSheet.OtherPerson)
        window.show()
        composeRule.onNodeWithText("Guardar S/\u00A050.00").assertIsNotEnabled()

        window.state = window.state.copy(otherPersonName = "Beto")

        composeRule.onNodeWithText("Guardar S/\u00A050.00").assertIsEnabled()
    }

    @Test
    fun `the keyboard of the name saves too`() {
        window.state = window.state.copy(openSheet = AddLoanSheet.OtherPerson, otherPersonName = "Beto")
        window.show()

        composeRule.onNodeWithContentDescription("Nombre").performImeAction()

        assertEquals(listOf<AddLoanIntent>(AddLoanIntent.OnOtherPersonConfirmed("Beto")), window.intents)
    }

    @Test
    fun `a failed save is told beside the new name`() {
        window.state = window.state.copy(
            openSheet = AddLoanSheet.OtherPerson,
            otherPersonName = "Beto",
            attempt = AddLoanAttempt.Failed,
            attemptCount = 1,
        )
        window.show()

        composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Error, "No se guardó. Prueba otra vez"),
        ).assertIsDisplayed()
    }

    @Test
    fun `naming the reader is refused beside the name`() {
        window.state = window.state.copy(
            openSheet = AddLoanSheet.OtherPerson,
            otherPersonName = "Tú",
            attempt = AddLoanAttempt.NamedTheReader,
            attemptCount = 1,
        )
        window.show()

        composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Error, "Tú no puedes ser la otra persona"),
        ).assertIsDisplayed()
    }

    @Test
    fun `a debt that was already noted is told beside the new name`() {
        window.state = window.state.copy(
            openSheet = AddLoanSheet.OtherPerson,
            otherPersonName = "Beto",
            attempt = AddLoanAttempt.AlreadyNoted(canNoteAnother = true),
            attemptCount = 1,
        )
        window.show()

        composeRule.onNode(
            SemanticsMatcher.expectValue(
                SemanticsProperties.Error,
                "Ya la habías anotado. Guarda otra vez para anotar otra",
            ),
        ).assertIsDisplayed()
    }

    @Test
    fun `a debt that was already noted is read aloud`() {
        window.state = window.state.copy(attempt = AddLoanAttempt.AlreadyNoted(canNoteAnother = true), attemptCount = 1)
        window.show()

        composeRule.onNode(hasContentDescription("Ya la habías anotado. Toca para anotar otra") and isLiveRegion)
            .assertIsDisplayed()
    }

    @Test
    fun `the pad waits to note another debt only while its words are on screen`() {
        val told: AddLoanUiState = window.state.copy(
            attempt = AddLoanAttempt.AlreadyNoted(canNoteAnother = false),
            isOnScreen = true,
        )
        window.show()

        listOf(KnownPeople.Loading, KnownPeople.Unread(isRetrying = false), told.knownPeople).forEach { people ->
            window.state = told.copy(knownPeople = people)
            composeRule.waitForIdle()

            val areWordsShown: Boolean = "Ya la habías anotado. Toca para anotar otra" in window.texts()
            assertEquals(areWordsShown, window.state.isWaitingUnderItsWords, "$people")
        }
    }

    @Test
    fun `an interest above the limit is refused beside its field`() {
        val interest: TypedInterest = TypedInterest("100").refusing("1000")
        window.state = window.state.copy(openSheet = AddLoanSheet.Interest, interest = interest)
        window.show()

        composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Error, "El interés llega hasta 100%"),
        ).assertIsDisplayed()
    }

    @Test
    fun `the interest is handed over as it is typed`() {
        window.state = window.state.copy(openSheet = AddLoanSheet.Interest)
        window.show()

        composeRule.onNodeWithContentDescription("Porcentaje sobre el monto").performTextInput("10")
        composeRule.waitForIdle()

        assertEquals(listOf<AddLoanIntent>(AddLoanIntent.OnInterestChange("10")), window.intents)
    }

    @Test
    fun `back closes only the sheet`() {
        window.show()
        AddLoanSheet.entries.forEach { sheet: AddLoanSheet ->
            window.intents.clear()
            window.state = addLoanWith(lentToAna.personName).copy(openSheet = sheet)
            composeRule.waitForIdle()

            composeRule.runOnUiThread { checkNotNull(ShadowDialog.getLatestDialog()).onBackPressed() }
            composeRule.waitForIdle()

            val close: AddLoanIntent = when (sheet) {
                AddLoanSheet.Interest -> AddLoanIntent.OnInterestClosed("")
                AddLoanSheet.Note -> AddLoanIntent.OnNoteClosed(window.state.note)
                AddLoanSheet.Day, AddLoanSheet.OtherPerson -> AddLoanIntent.OnSheetDismissed
            }
            assertEquals(listOf(close), window.intents.toList(), "$sheet")
            window.state = window.state.copy(openSheet = null)
            composeRule.waitForIdle()
        }
    }
}
