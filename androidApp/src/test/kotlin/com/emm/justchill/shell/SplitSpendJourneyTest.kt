package com.emm.justchill.shell

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.PersonPaymentRepository
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionUpdate
import com.emm.justchill.core.presentation.format.CURRENCY_PREFIX
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class SplitSpendJourneyTest {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val accountId: AccountId = AccountId("yape")
    private val lunchId: TransactionId = TransactionId("lunch")
    private val splitMessage: SemanticsMatcher =
        hasText("Repartiste ${CURRENCY_PREFIX}80.00. Te deben ${CURRENCY_PREFIX}40.00")
    private val leaveButton: SemanticsMatcher = hasText("Salir sin guardar") and hasClickAction()
    private val readersShare: SemanticsMatcher =
        movementRow("Almuerzo") and hasContentDescription("Gasto ${CURRENCY_PREFIX}40.00")
    private val lunchTime: LocalDateTime = LocalDateTime(2026, Month.AUGUST, 14, 13, 0)

    private lateinit var systemBack: OnBackPressedDispatcher

    @Before
    fun openTheSplitOfTheLunch() {
        runBlocking { saveTheLunch() }
        composeRule.setContent {
            systemBack = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
            KoinIsolatedContext(host.app) { AppNavHost() }
        }
        composeRule.openFromInicio("Almuerzo")
        composeRule.openTheSplit()
    }

    @Test
    fun `a confirmed split lands on Inicio with the reader's share`() {
        composeRule.splitWith("Ana")

        composeRule.waitUntilDrawn(splitMessage)
        composeRule.tab("Inicio").assertIsDisplayed()
        composeRule.waitUntilOnInicio(readersShare)
        composeRule.onNode(readersShare).assertIsDisplayed()
    }

    @Test
    fun `a confirmed split lends the other share`() {
        composeRule.splitWith("Ana")
        composeRule.waitUntilDrawn(splitMessage)

        val lent: Loan = lentToAna().single()
        assertEquals(Money(4_000L), lent.totalDue)
        assertEquals("Almuerzo", lent.note)
        assertEquals(lunchTime, lent.lentAt)
    }

    @Test
    fun `a double tap on the save writes one split at 16 ms`() = assertOneSplitFromTwoTaps(gapMillis = 16L)

    @Test
    fun `a double tap on the save writes one split at 100 ms`() = assertOneSplitFromTwoTaps(gapMillis = 100L)

    @Test
    fun `a double tap on the save writes one split at 180 ms`() = assertOneSplitFromTwoTaps(gapMillis = 180L)

    @Test
    fun `a save tapped while the page leaves writes nothing`() {
        composeRule.addToTheSplit("Ana")

        goBackUntilAsked()

        composeRule.mainClock.autoAdvance = false
        composeRule.onNode(leaveButton).performClick()
        composeRule.mainClock.advanceTimeBy(DOUBLE_TAP_GAP_MILLIS)
        composeRule.onNode(saveSplitButton).performClick()
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        assertEquals(emptyList(), lentToAna())
        assertEquals(Money(8_000L), storedLunch())
    }

    @Test
    fun `a spend edited meanwhile is not written over`() {
        composeRule.addToTheSplit("Ana")

        runBlocking {
            host.get<TransactionRepository>().update(
                lunchId,
                TransactionUpdate(TransactionType.Spend, Money(9_000L), "Almuerzo", accountId, null, lunchTime),
            )
        }

        composeRule.waitUntilDrawn(hasText("El gasto cambió mientras lo repartías. Revisa las partes"))
        composeRule.onNode(saveSplitButton).assertIsNotEnabled().performClick()
        assertEquals(emptyList(), lentToAna())
        assertEquals(Money(9_000L), storedLunch())
    }

    @Test
    fun `back from the split changes nothing`() {
        composeRule.addToTheSplit("Ana")

        goBackUntilAsked()
        composeRule.onNode(leaveButton).performClick()

        composeRule.waitUntilDrawn(hasContentDescription("Borrar gasto"))
        assertEquals(Money(8_000L), storedLunch())
        assertEquals(emptyList(), lentToAna())
    }

    @Test
    fun `back pressed again while the page leaves does not ask again`() {
        composeRule.addToTheSplit("Ana")
        goBackUntilAsked()

        composeRule.mainClock.autoAdvance = false
        composeRule.onNode(leaveButton).performClick()
        composeRule.mainClock.advanceTimeBy(DOUBLE_TAP_GAP_MILLIS)
        composeRule.runOnUiThread { systemBack.onBackPressed() }
        composeRule.mainClock.advanceTimeBy(DOUBLE_TAP_GAP_MILLIS)

        composeRule.onNode(leaveButton).assertDoesNotExist()
    }

    private fun goBackUntilAsked() {
        composeRule.onNode(hasContentDescription("Volver")).performClick()
        composeRule.waitUntilDrawn(leaveButton)
        composeRule.waitForIdle()
    }

    private fun assertOneSplitFromTwoTaps(gapMillis: Long) {
        composeRule.addToTheSplit("Ana")

        composeRule.mainClock.autoAdvance = false
        composeRule.onNode(saveSplitButton).performClick()
        composeRule.mainClock.advanceTimeBy(gapMillis)
        composeRule.onNode(saveSplitButton).performClick()
        composeRule.mainClock.autoAdvance = true
        composeRule.waitUntilDrawn(splitMessage)

        assertEquals(listOf(Money(4_000L)), lentToAna().map(Loan::totalDue))
        assertEquals(Money(4_000L), storedLunch())
    }

    private fun lentToAna(): List<Loan> = runBlocking {
        host.get<PersonPaymentRepository>().loansWithPerson("ana", LoanDirection.Lent).first().balances.map { it.loan }
    }

    private fun storedLunch(): Money? = runBlocking { host.get<TransactionRepository>().find(lunchId)?.amount }

    private suspend fun saveTheLunch() {
        host.get<AccountRepository>().create(AccountUpsert(accountId, "Yape"))
        host.get<TransactionRepository>().create(
            lunchId,
            TransactionInsert(
                type = TransactionType.Spend,
                amount = Money(8_000L),
                description = "Almuerzo",
                categoryId = null,
                occurredAt = lunchTime,
                accountId = accountId,
            ),
        )
    }
}
