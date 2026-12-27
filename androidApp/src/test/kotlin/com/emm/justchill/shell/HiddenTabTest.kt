package com.emm.justchill.shell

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
import com.emm.justchill.core.domain.loan.CreateLoanUseCase
import com.emm.justchill.core.domain.loan.DeleteLoanUseCase
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanInsert
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.backup.BackupRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class HiddenTabTest {

    private val exportedJson: CompletableDeferred<String> = CompletableDeferred()

    private val slowBackupRepository: BackupRepository = mockk {
        every { observeLatestLocalChangeAt() } returns flowOf(null)
        coEvery { exportToJson(any(), any()) } coAnswers { exportedJson.await() }
    }

    @get:Rule(order = 0)
    val host = AppHostRule(overrides = module { factory { slowBackupRepository } })

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var addShortcutTaps: Int by mutableIntStateOf(0)

    @Test
    fun `a loan deleted while its tab is hidden is closed when the tab comes back`() {
        val loan: Loan = lendToAna()
        openApp()
        composeRule.tab("Cuentas").performClick()
        composeRule.onNode(hasText("Te deben") and hasClickAction()).performClick()
        composeRule.onNodeWithText("Ana").performClick()
        composeRule.onNodeWithText("Prestado", substring = true).performClick()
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
        composeRule.onNodeWithText("Exportar mi data").performClick()
        composeRule.onNodeWithText("Respaldo completo").performClick()
        composeRule.tab("Cuentas").performClick()
        composeRule.waitForIdle()

        exportedJson.complete("{}")
        composeRule.tab("Más").performClick()

        composeRule.tab("Más").assertIsSelected()
        composeRule.onNodeWithText("No pude exportar tu data. Inténtalo de nuevo.").assertIsDisplayed()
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
