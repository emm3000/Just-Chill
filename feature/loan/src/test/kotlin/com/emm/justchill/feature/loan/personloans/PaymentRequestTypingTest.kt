package com.emm.justchill.feature.loan.personloans

import androidx.activity.ComponentActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanWithPayments
import com.emm.justchill.core.testing.FakePersonLoansRepository
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.feature.loan.PageRule
import com.emm.justchill.feature.loan.cursor
import com.emm.justchill.feature.loan.inOneFrame
import com.emm.justchill.feature.loan.messageField
import com.emm.justchill.feature.loan.show
import com.emm.justchill.feature.loan.shownText
import com.emm.justchill.feature.loan.tapping
import com.emm.justchill.feature.loan.today
import com.emm.justchill.feature.loan.type
import com.emm.justchill.feature.loan.typing
import com.emm.justchill.feature.loan.undoTyping
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

private const val SEND: String = "Enviar por…"
private const val COPY: String = "Copiar"

@RunWith(RobolectricTestRunner::class)
class PaymentRequestTypingTest {

    @get:Rule
    val composeRule: PageRule = createAndroidComposeRule<ComponentActivity>()

    private val loans: MutableStateFlow<List<LoanWithPayments>> = MutableStateFlow(listOf(birthdayLunch))
    private val effects: MutableList<PersonLoansEffect> = mutableListOf()
    private var viewModel: PersonLoansViewModel = newViewModel()

    @Test
    fun `a letter typed in the frame of the button is sent`() {
        change("Hola, An")

        composeRule.inOneFrame(message().typing("a"), button(SEND).tapping())

        assertEquals(listOf<PersonLoansEffect>(PersonLoansEffect.SharePaymentRequest("Hola, Ana")), effects)
    }

    @Test
    fun `a letter typed in the frame of the copy is copied`() {
        change("Hola, An")

        composeRule.inOneFrame(message().typing("a"), button(COPY).tapping())

        assertEquals(listOf<PersonLoansEffect>(PersonLoansEffect.CopyPaymentRequest("Hola, Ana")), effects)
    }

    @Test
    fun `a message emptied in the frame of the button is not sent`() {
        change("Hola")
        message().performTextInputSelection(TextRange(0, 4))

        composeRule.inOneFrame(message().typing(" "), button(SEND).tapping())

        assertEquals(" ", message().shownText())
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `a message brought back by undo is the one sent`() {
        change("Hola, Ana")
        message().performTextReplacement("Págame")
        composeRule.undoTyping(message())
        assertEquals("Hola, Ana", message().shownText())

        press(SEND)

        assertEquals(listOf<PersonLoansEffect>(PersonLoansEffect.SharePaymentRequest("Hola, Ana")), effects)
    }

    @Test
    fun `a message that came back after a recreation is sent as it is shown`() {
        change("Hola, An")
        composeRule.type(message(), "a")
        message().performTextInputSelection(TextRange(2))
        composeRule.activityRule.scenario.recreate()
        showSheet()
        assertEquals("Hola, Ana" to TextRange(2), message().run { shownText() to cursor() })

        press(SEND)

        assertEquals(listOf<PersonLoansEffect>(PersonLoansEffect.SharePaymentRequest("Hola, Ana")), effects)
    }

    @Test
    fun `a message asked for after the process ends is the one of the debts`() {
        change("Hola, Ana")
        viewModel = newViewModel()
        composeRule.activityRule.scenario.recreate()
        ask()
        composeRule.onNodeWithText(messageOf(birthdayLunch)).assertIsDisplayed()

        press(SEND)

        val sent: PersonLoansEffect = PersonLoansEffect.SharePaymentRequest(messageOf(birthdayLunch))
        assertEquals(listOf(sent), effects)
    }

    @Test
    fun `a message nobody is changing follows a payment noted elsewhere`() {
        ask()

        loans.value = listOf(concertTickets)
        composeRule.waitForIdle()
        composeRule.onNodeWithText(messageOf(concertTickets)).assertIsDisplayed()
        press(SEND)

        val sent: PersonLoansEffect = PersonLoansEffect.SharePaymentRequest(messageOf(concertTickets))
        assertEquals(listOf(sent), effects)
    }

    @Test
    fun `a message being changed stays when a payment is noted elsewhere`() {
        change("Hola, Ana")

        loans.value = listOf(concertTickets)
        composeRule.waitForIdle()
        assertEquals("Hola, Ana", message().shownText())
        press(SEND)

        assertEquals(listOf<PersonLoansEffect>(PersonLoansEffect.SharePaymentRequest("Hola, Ana")), effects)
    }

    @Test
    fun `the button follows the field`() {
        change(" ")
        button(SEND).assertIsNotEnabled()

        composeRule.type(message(), "a")

        button(SEND).assertIsEnabled()
    }

    private fun newViewModel(): PersonLoansViewModel = PersonLoansViewModel(
        personKey = "ana torres",
        personName = "Ana Torres",
        direction = LoanDirection.Lent,
        personLoansRepository = FakePersonLoansRepository { loans },
        todayFlow = FakeTodayFlow(MutableStateFlow(today)),
    )

    private fun messageOf(loan: LoanWithPayments): String = checkNotNull(personState(loan).paymentRequest)

    private fun change(text: String) {
        ask()
        press("Cambiar el texto")
        message().performTextReplacement(text)
        composeRule.waitForIdle()
    }

    private fun ask() {
        showSheet()
        viewModel.onIntent(PersonLoansIntent.PaymentRequestClicked)
        composeRule.waitForIdle()
    }

    private fun showSheet() {
        composeRule.show {
            val state: PersonLoansUiState by viewModel.state.collectAsStateWithLifecycle()
            LaunchedEffect(viewModel) { viewModel.effect.collect { effects += it } }
            OpenPaymentRequest(state = state, onIntent = viewModel::onIntent)
        }
    }

    private fun press(label: String) {
        button(label).performClick()
        composeRule.waitForIdle()
    }

    private fun button(label: String): SemanticsNodeInteraction = composeRule.onNodeWithText(label)

    private fun message(): SemanticsNodeInteraction = composeRule.messageField()
}
