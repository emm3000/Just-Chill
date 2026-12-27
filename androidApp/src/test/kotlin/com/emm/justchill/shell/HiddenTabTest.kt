package com.emm.justchill.shell

import android.app.Application
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.emm.justchill.core.domain.loan.CreateLoanUseCase
import com.emm.justchill.core.domain.loan.DeleteLoanUseCase
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanInsert
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.transaction.TransactionStatsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowApplication
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class HiddenTabTest {

    private val backupRepository = FakeBackupRepository()

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            factory<BackupRepository> { backupRepository }
            factory<TransactionStatsRepository> { UnreadableTransactionStatsRepository() }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var addShortcutTaps: Int by mutableIntStateOf(0)

    @Test
    fun `a loan deleted while its tab is hidden is closed when the tab comes back`() {
        val loan: Loan = lendToAna()
        openApp()
        composeRule.tab("Cuentas").performClick()
        composeRule.onNode(hasText("Te deben") and hasClickAction()).performClick()
        composeRule.onNodeWithContentDescription("Ana, te debe", substring = true).performClick()
        composeRule.onNode(hasText("Prestado", substring = true) and hasClickAction()).performClick()
        composeRule.onNodeWithContentDescription("Editar préstamo").assertIsDisplayed()
        leaveThroughThePad()

        runBlocking { host.get<DeleteLoanUseCase>()(loan.id) }
        composeRule.tab("Cuentas").performClick()

        composeRule.onNodeWithContentDescription("Editar préstamo").assertDoesNotExist()
    }

    @Test
    fun `an export that finishes while its tab is hidden says it was not saved`() {
        openApp()
        composeRule.tab("Más").performClick()
        askForAnExport()
        composeRule.tab("Cuentas").performClick()
        composeRule.waitForIdle()

        backupRepository.finishExport("{}")
        composeRule.tab("Más").performClick()

        composeRule.tab("Más").assertIsSelected()
        composeRule.onNodeWithText("No pude exportar tu data. Inténtalo de nuevo.").assertIsDisplayed()
    }

    @Test
    fun `an export retried under an error message opens the picker at once and never on the next visit`() {
        openApp()
        composeRule.tab("Más").performClick()
        askForAnExport()
        backupRepository.failExport(DomainException.DatabaseError(IllegalStateException("disk I/O error")))
        composeRule.onNodeWithText("Hubo un problema guardando tu data").assertIsDisplayed()

        askForAnExport()
        backupRepository.finishExport("{}")
        composeRule.waitForIdle()
        val openedOnTheRetry: List<String?> = openedScreens()
        composeRule.tab("Cuentas").performClick()
        composeRule.tab("Más").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf<String?>(Intent.ACTION_CREATE_DOCUMENT), openedOnTheRetry)
        assertEquals(emptyList(), openedScreens(), "Nothing may open unprompted when the tab comes back")
    }

    @Test
    fun `a report shared under an error message opens the share sheet at once and never on the next visit`() {
        openApp()
        composeRule.tab("Reporte").performClick()
        composeRule.onNodeWithText("Hubo un problema guardando tu data").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Compartir reporte").performClick()
        composeRule.waitForIdle()
        val openedOnTheTap: List<String?> = openedScreens()
        composeRule.tab("Cuentas").performClick()
        composeRule.tab("Reporte").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf<String?>(Intent.ACTION_CHOOSER), openedOnTheTap)
        assertEquals(emptyList(), openedScreens(), "Nothing may open unprompted when the tab comes back")
    }

    private fun askForAnExport() {
        composeRule.onNodeWithText("Exportar mi data").performScrollTo().performClick()
        composeRule.onNodeWithText("Respaldo completo").performClick()
        composeRule.waitForIdle()
    }

    private fun openedScreens(): List<String?> {
        val application: ShadowApplication = shadowOf(ApplicationProvider.getApplicationContext<Application>())
        return generateSequence { application.nextStartedActivity }.map { it.action }.toList()
    }

    private fun openApp() {
        composeRule.setContent {
            KoinIsolatedContext(host.app) {
                val action: String? = if (addShortcutTaps > 0) ACTION_ADD_TRANSACTION else null
                AppNavHost(shortcut = ShortcutIntent(action = action), shortcutRequestId = addShortcutTaps)
            }
        }
    }

    private fun leaveThroughThePad() {
        addShortcutTaps += 1
        composeRule.onNodeWithContentDescription("Gastado en", substring = true).performClick()
        composeRule.tab("Movimientos").assertIsSelected()
    }

    private fun lendToAna(): Loan = runBlocking {
        host.get<CreateLoanUseCase>()(
            LoanInsert(
                personName = "Ana",
                principal = Money(20_000L),
                interestBps = 0,
                note = LOAN_NOTE,
                lentAt = LocalDateTime(2026, Month.AUGUST, 3, 9, 0),
            ),
        )
        host.get<LoanRepository>().loansWithBalance("ana").first().single().loan
    }

    private companion object {
        const val LOAN_NOTE: String = "Pasajes"
    }
}
