package com.emm.justchill.shell

import android.app.Application
import android.content.Intent
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.emm.justchill.core.domain.loan.CreateLoanUseCase
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanInsert
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class ShareSheetTest {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `the share sheet of a report is titled as a report`() {
        host.saveASpend()
        openApp()
        composeRule.tab("Reporte").performClick()

        composeRule.tapOnceDrawn(hasContentDescription("Compartir el resumen"))

        assertEquals("Compartir el resumen", openedShareSheet().getStringExtra(Intent.EXTRA_TITLE))
    }

    @Test
    fun `the share sheet of a payment request is titled as a message`() {
        askAnaForHerLoans()

        assertEquals("Compartir mensaje", openedShareSheet().getStringExtra(Intent.EXTRA_TITLE))
    }

    @Test
    fun `the share sheet carries the message as plain text`() {
        askAnaForHerLoans()

        val shared: Intent? = openedShareSheet().getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)

        assertEquals("text/plain", shared?.type)
        assertEquals(
            "Hola, Ana. ¿Me puedes pagar los S/\u00A0200.00 cuando tengas? Son del 3 de agosto. ¡Gracias!",
            shared?.getStringExtra(Intent.EXTRA_TEXT),
        )
    }

    private fun askAnaForHerLoans() {
        lendToAna()
        openApp()
        composeRule.openDeudas()
        composeRule.tapOnceDrawn(hasContentDescription("te debe", substring = true))
        composeRule.tapOnceDrawn(hasText("Pedirle la plata"))
        composeRule.tapOnceDrawn(hasText("Enviar por…"))
    }

    private fun openedShareSheet(): Intent {
        composeRule.waitForIdle()
        val application: Application = ApplicationProvider.getApplicationContext()
        return checkNotNull(shadowOf(application).nextStartedActivity)
    }

    private fun openApp() {
        composeRule.setContent {
            KoinIsolatedContext(host.app) {
                AppNavHost(shortcut = ShortcutIntent(action = null), shortcutRequestId = 0)
            }
        }
    }

    private fun lendToAna(): Unit = runBlocking {
        val _: Loan = host.get<CreateLoanUseCase>()(
            LoanId("loan-ana"),
            LoanInsert(
                direction = LoanDirection.Lent,
                personName = "Ana",
                principal = Money(20_000L),
                interestBps = 0,
                note = "",
                lentAt = LocalDateTime(2026, Month.AUGUST, 3, 9, 0),
            ),
        )
    }
}
