package com.emm.justchill.shell

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.emm.justchill.core.database.loan.DefaultLoanRepository
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.loan.CreateLoanUseCase
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanInsert
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private const val LOAN_NOTE: String = "Pasajes"
private const val UNREADABLE: String = "No pudimos leer tu data"
private const val UNREACHABLE: String = "Sin conexión — revisa tu internet"
private const val UNREADABLE_FILE: String = "No pudimos leer ese archivo"
private const val CATEGORY_CREATED: String = "Categoría «Zapatos» creada"
private const val PAGES_ABOVE_MORE: Int = 4
private const val LONGER_THAN_THE_RETRIES_MILLIS: Long = 10_000L
private const val LONGER_THAN_A_MESSAGE_MILLIS: Long = 11_000L

@RunWith(RobolectricTestRunner::class)
class HostMessagesTest {

    private val backupRepository = FakeBackupRepository()
    private val documentPicker = DocumentPicker()

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            factory<AccountRepository> { UnwritableAccountRepository() }
            factory<BackupRepository> { backupRepository }
            factory<LoanRepository> { UnreadablePeopleLoanRepository(DefaultLoanRepository(get())) }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `a message still waiting its turn when the pad opens is read when the pad closes`() {
        openApp()
        composeRule.tab("Más").performClick()
        failAnExport(DomainException.DatabaseReadError(IllegalStateException("disk I/O error")))
        failAnExport()
        composeRule.onNodeWithText(UNREADABLE).assertIsDisplayed()

        openThePad()
        composeRule.onNodeWithText(UNREADABLE).assertDoesNotExist()
        composeRule.onNodeWithText(UNREACHABLE).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()
        composeRule.onNodeWithText(UNREADABLE).assertIsDisplayed()
        composeRule.mainClock.advanceTimeBy(LONGER_THAN_A_MESSAGE_MILLIS)

        composeRule.onNodeWithText(UNREACHABLE).assertIsDisplayed()
    }

    @Test
    fun `an error the pad interrupted is read in full when the pad closes, and only once`() {
        openApp()
        composeRule.tab("Más").performClick()
        failAnExport()
        composeRule.onNodeWithText(UNREACHABLE).assertIsDisplayed()

        openThePad()
        composeRule.mainClock.advanceTimeBy(LONGER_THAN_A_MESSAGE_MILLIS)
        composeRule.onNodeWithText(UNREACHABLE).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        composeRule.onNodeWithText(UNREACHABLE).assertIsDisplayed()
        composeRule.mainClock.advanceTimeBy(LONGER_THAN_A_MESSAGE_MILLIS)
        openThePad()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()
        composeRule.onNodeWithText(UNREACHABLE).assertDoesNotExist()
    }

    @Test
    fun `a file refused while the pad is open is told once the pad closes`() {
        val document = HeldDocument(id = "msf:1", json = null)
        openApp()
        composeRule.tab("Más").performClick()
        composeRule.openTheImportPicker()
        openThePad()

        composeRule.runOnUiThread { documentPicker.pick(document) }
        composeRule.finishReading(document)

        composeRule.onNodeWithText(UNREADABLE_FILE).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()
        composeRule.waitUntilDrawn(hasText(UNREADABLE_FILE))
        composeRule.onNodeWithText(UNREADABLE_FILE).assertIsDisplayed()
    }

    @Test
    fun `an error waits under any screen opened over it and is read on the way back`() {
        openApp()
        composeRule.tab("Más").performClick()
        failAnExport()

        composeRule.onNodeWithText("Categorías").performClick()
        composeRule.onNodeWithText(UNREACHABLE).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Volver").performClick()

        composeRule.onNodeWithText(UNREACHABLE).assertIsDisplayed()
    }

    @Test
    fun `the error of a form leaves with its form instead of covering the pad`() {
        lendToAna()
        openApp()
        composeRule.openDeudas()
        composeRule.tapOnceDrawn(hasContentDescription("te debe", substring = true))
        composeRule.tapOnceDrawn(hasText(LOAN_NOTE))
        composeRule.tapOnceDrawn(hasContentDescription("Editar préstamo"))
        composeRule.waitUntil(timeoutMillis = LONGER_THAN_THE_RETRIES_MILLIS) {
            composeRule.onAllNodesWithText(UNREADABLE).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(UNREADABLE).assertIsDisplayed()
        repeat(PAGES_ABOVE_MORE) {
            composeRule.onNodeWithContentDescription("Volver").performClick()
            composeRule.waitForIdle()
        }

        openThePad()

        composeRule.onNodeWithText(UNREADABLE).assertDoesNotExist()
    }

    @Test
    fun `the message of a created category stays up when its form closes`() {
        openApp()
        saveACategory()

        composeRule.waitUntilDrawn(hasText(CATEGORY_CREATED))
        composeRule.mainClock.advanceTimeBy(1_000L)

        composeRule.onNodeWithText(CATEGORY_CREATED).assertIsDisplayed()
    }

    private fun lendToAna(): Unit = runBlocking {
        val _: Loan = host.get<CreateLoanUseCase>()(
            LoanId("loan-ana"),
            LoanInsert(
                direction = LoanDirection.Lent,
                personName = "Ana",
                principal = Money(20_000L),
                interestBps = 0,
                note = LOAN_NOTE,
                lentAt = LocalDateTime(2026, Month.AUGUST, 3, 9, 0),
            ),
        )
    }

    private fun saveACategory() {
        composeRule.tab("Más").performClick()
        composeRule.onNodeWithText("Categorías").performClick()
        composeRule.onNodeWithContentDescription("Nueva categoría").performClick()
        composeRule.onNodeWithText("ej. Comida").performTextInput("Zapatos")
        composeRule.onNodeWithText("Crear «Zapatos»").performClick()
    }

    private fun failAnExport(
        failure: DomainException = DomainException.NetworkUnavailable(IllegalStateException("offline")),
    ) {
        composeRule.askForAFullBackup()
        backupRepository.failExport(failure)
        composeRule.waitForIdle()
    }

    private fun openThePad() {
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
        composeRule.waitUntilDrawn(hasText("Crear cuenta"))
        composeRule.onNodeWithText("Crear cuenta").assertIsDisplayed()
    }

    private fun openApp() {
        composeRule.setContent { KoinIsolatedContext(host.app) { documentPicker.Provide { AppNavHost() } } }
    }
}
