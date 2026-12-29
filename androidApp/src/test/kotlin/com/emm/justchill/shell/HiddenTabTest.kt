package com.emm.justchill.shell

import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.loan.CreateLoanUseCase
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanInsert
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class HiddenTabTest {

    private val backupRepository = FakeBackupRepository()

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            factory<BackupRepository> { backupRepository }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var addShortcutTaps: Int by mutableIntStateOf(0)

    @Test
    fun `a loan deleted while its tab is hidden is told when the tab comes back`() {
        val loan: Loan = lendToAna()
        createWhatThePadNeeds()
        openApp()
        composeRule.openDeudas()
        composeRule.tapOnceDrawn(hasContentDescription("te debe", substring = true))
        composeRule.tapOnceDrawn(hasText(LOAN_NOTE) and hasClickAction())
        composeRule.waitUntilDrawn(hasContentDescription("Borrar deuda"))
        composeRule.onNodeWithContentDescription("Borrar deuda").assertIsDisplayed()
        leaveThroughThePad()

        runBlocking { host.get<LoanRepository>().delete(loan.id) }
        composeRule.tab("Deudas").performClick()

        composeRule.waitUntilDrawn(hasText("Esta deuda ya no está"))
        composeRule.onNodeWithContentDescription("Borrar deuda").assertDoesNotExist()
    }

    @Test
    fun `an export that finishes while its page is covered says it was not saved`() {
        openApp()
        composeRule.openAjustes()
        composeRule.askForAFullBackup()
        openThePad()

        backupRepository.finishExport("{}")
        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        composeRule.onNodeWithText("Ajustes").assertIsDisplayed()
        composeRule.onNodeWithText("No pudimos guardar tu copia. Prueba otra vez.").assertIsDisplayed()
    }

    @Test
    fun `an export retried under an error message opens the picker at once and never on the next visit`() {
        openApp()
        composeRule.openAjustes()
        composeRule.askForAFullBackup()
        backupRepository.failExport(
            DomainException.DatabaseReadError(IllegalStateException("disk I/O error"), isDefect = true),
        )
        composeRule.onNodeWithText("No pudimos leer tu data").assertIsDisplayed()

        composeRule.askForAFullBackup()
        backupRepository.finishExport("{}")
        composeRule.waitForIdle()
        val openedOnTheRetry: List<String?> = takeOpenedScreens()
        openThePad()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf<String?>(Intent.ACTION_CREATE_DOCUMENT), openedOnTheRetry)
        assertEquals(emptyList(), takeOpenedScreens(), "Nothing may open unprompted when the page comes back")
    }

    @Test
    fun `a shared report opens the share sheet at once and never on the next visit`() {
        host.saveASpend()
        openApp()
        composeRule.tab("Resumen").performClick()

        composeRule.tapOnceDrawn(hasContentDescription("Compartir el resumen"))
        composeRule.waitForIdle()
        val openedOnTheTap: List<String?> = takeOpenedScreens()
        composeRule.tab("Deudas").performClick()
        composeRule.tab("Resumen").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf<String?>(Intent.ACTION_CHOOSER), openedOnTheTap)
        assertEquals(emptyList(), takeOpenedScreens(), "Nothing may open unprompted when the tab comes back")
    }

    private fun openApp() {
        composeRule.setContent {
            KoinIsolatedContext(host.app) {
                val action: String? = if (addShortcutTaps > 0) ACTION_ADD_TRANSACTION else null
                AppNavHost(shortcut = ShortcutIntent(action = action), shortcutRequestId = addShortcutTaps)
            }
        }
    }

    private fun openThePad() {
        addShortcutTaps += 1
        composeRule.waitUntilDrawn(hasContentDescription("Cerrar"))
    }

    private fun leaveThroughThePad() {
        openThePad()
        composeRule.tapOnceDrawn(hasContentDescription("5"))
        composeRule.tapOnceDrawn(hasContentDescription("Guardar S/\u00A05.00 en Comida"))
        composeRule.waitUntilDrawn(isTab("Inicio"))
        composeRule.tab("Inicio").assertIsSelected()
    }

    private fun createWhatThePadNeeds(): Unit = runBlocking {
        host.get<AccountRepository>().create(AccountUpsert(AccountId("yape"), "Yape"))
        host.get<CategoryRepository>().create(
            CategoryUpsert(CategoryId("food"), "Comida", "food", "orange", CategoryType.Spend),
        )
    }

    private fun lendToAna(): Loan = runBlocking {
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
        host.get<LoanRepository>().loansWithBalance("ana").first().single().loan
    }

    private companion object {
        const val LOAN_NOTE: String = "Pasajes"
    }
}
