package com.emm.justchill.feature.loan.personloans

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.loan.isBroken
import com.emm.justchill.feature.loan.textLayout
import com.emm.justchill.feature.loan.words
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi", fontScale = 1.3f)
class PaymentRequestSheetTest(private val theme: String, private val isDark: Boolean) {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<PersonLoansIntent> = mutableListOf()

    @Test
    fun `the message is read before it is sent`() {
        val state: PersonLoansUiState = asking()
        render(state)

        composeRule.onNodeWithText("Pídele la plata a Ana Torres").assertIsDisplayed()
        composeRule.onNodeWithText(checkNotNull(state.paymentRequest)).assertIsDisplayed()
        assertEquals(emptyList(), intents)
    }

    @Test
    fun `each action asks for its own thing`() {
        render(asking())

        listOf("Enviar por…", "Cambiar el texto", "Copiar").forEach { label: String ->
            composeRule.onNodeWithText(label).performClick()
        }

        assertEquals(
            listOf(
                PersonLoansIntent.PaymentRequestSendClicked(typedText = null),
                PersonLoansIntent.PaymentRequestChangeClicked,
                PersonLoansIntent.PaymentRequestCopyClicked(typedText = null),
            ),
            intents.toList(),
        )
    }

    @Test
    fun `a text being changed takes more than one line`() {
        render(asking(PaymentRequestDraft(typedText = "Hola", isBeingChanged = true)))

        composeRule.onNodeWithContentDescription("Mensaje").performTextReplacement("Hola\nAna")
        composeRule.waitForIdle()

        assertEquals(listOf<PersonLoansIntent>(PersonLoansIntent.PaymentRequestTextChanged("Hola\nAna")), intents)
    }

    @Test
    fun `an empty text is not sent`() {
        render(asking(PaymentRequestDraft(typedText = " ", isBeingChanged = true)))

        composeRule.onNodeWithText("Enviar por…").assertIsNotEnabled()
    }

    @Test
    @Config(qualifiers = "w360dp-h420dp-xxhdpi")
    fun `a long message leaves its actions in sight over the keyboard`() {
        val longMessage: String = List(40) { "Una línea" }.joinToString("\n")
        render(asking(PaymentRequestDraft(typedText = longMessage, isBeingChanged = true)))

        composeRule.onNodeWithText("Enviar por…").assertIsDisplayed()
        composeRule.onNodeWithText("Copiar").assertIsDisplayed()
    }

    @Test
    fun `every word of the sheet is whole`() {
        render(asking())

        assertEquals(emptyList(), brokenTexts(), theme)
        composeRule.onNodeWithText("Copiar").assertIsDisplayed()
    }

    @Test
    fun `every word is whole while the text is changed`() {
        render(asking(PaymentRequestDraft(isBeingChanged = true)))

        assertEquals(emptyList(), brokenTexts(), theme)
        composeRule.onNodeWithText("Enviar por…").assertIsDisplayed()
    }

    private fun asking(draft: PaymentRequestDraft = PaymentRequestDraft()): PersonLoansUiState =
        personState(concertTickets, birthdayLunch).copy(requestDraft = draft)

    private fun brokenTexts(): List<String> = composeRule
        .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
        .fetchSemanticsNodes()
        .map { node -> node.textLayout() }
        .filter { layout -> layout.isBroken() }
        .map { layout -> layout.words() }

    private fun render(state: PersonLoansUiState) {
        composeRule.setContent {
            EmmTheme(isDark = isDark) { OpenPaymentRequest(state = state, onIntent = { intents += it }) }
        }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes(): List<Array<Any>> = listOf(arrayOf("Oscuro", true), arrayOf("Claro", false))
    }
}
