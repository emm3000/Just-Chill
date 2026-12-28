package com.emm.justchill.feature.transaction.capture

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.transaction.CreateTransactionUseCase
import com.emm.justchill.core.ui.theme.EmmTheme
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.time.Clock
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
class PadExitTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val lima: TimeZone = TimeZoneContext.System.get("America/Lima")
    private val today: LocalDate = LocalDate(2026, Month.AUGUST, 10)
    private val onlyAccount: Account = Account(AccountId("yape"), "Yape")

    private val fixedClock: Clock = object : Clock {
        override fun now(): Instant = Instant.fromEpochMilliseconds(
            LocalDateTime(today, LocalTime(14, 30))
                .toInstant(lima, TransitionHandler.USE_OFFSET_BEFORE)
                .toEpochMilliseconds(),
        )
    }

    private fun padViewModel(
        createTransaction: CreateTransactionUseCase = mockk(relaxed = true),
    ): AddTransactionViewModel = addTransactionViewModel(
        createTransaction = createTransaction,
        todayDates = MutableStateFlow(today),
        clock = fixedClock,
        zone = lima,
        accountRepository = mockk { every { all() } returns flowOf(listOf(onlyAccount)) },
        categoryRepository = mockk { every { all() } returns flowOf(emptyList()) },
    )

    @Test
    fun `the close key leaves the pad once`() {
        var closed: Int = 0

        composeRule.setContent {
            EmmTheme {
                AddTransactionScreenContent(
                    state = AddTransactionUiState(today = today),
                    onIntent = {},
                    onClose = { closed += 1 },
                    onOpenTransactions = {},
                    onSave = {},
                )
            }
        }

        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        assertEquals(1, closed)
    }

    @Test
    fun `a saved movement leaves through the save exit, never through the close key`() {
        val vm: AddTransactionViewModel = padViewModel()
        val exits: MutableList<String> = mutableListOf()

        composeRule.setContent {
            EmmTheme {
                AddTransactionScreen(
                    vm = vm,
                    onClose = { exits += "close" },
                    onSaveSuccess = { exits += "saved" },
                    snackbarHostState = SnackbarHostState(),
                    onOpenTransactions = {},
                )
            }
        }
        composeRule.waitUntil { vm.state.value.accountSelected == onlyAccount }

        vm.onIntent(AddTransactionIntent.OnAmountChange("8540"))
        vm.onIntent(AddTransactionIntent.OnSave)
        composeRule.waitUntil { exits.isNotEmpty() }
        composeRule.waitForIdle()

        assertEquals(listOf("saved"), exits)
    }

    @Test
    fun `a save right after an error leaves the pad while the message is still up`() {
        val snackbarHostState = SnackbarHostState()
        val createTransaction: CreateTransactionUseCase = mockk {
            coEvery { this@mockk.invoke(any()) } throws DomainException.Busy("locked") andThen TransactionId("tx-1")
        }
        val vm: AddTransactionViewModel = padViewModel(createTransaction)
        var saves: Int = 0

        composeRule.setContent {
            EmmTheme {
                AddTransactionScreen(
                    vm = vm,
                    onClose = {},
                    onSaveSuccess = { saves += 1 },
                    snackbarHostState = snackbarHostState,
                    onOpenTransactions = {},
                )
            }
        }
        composeRule.waitUntil { vm.state.value.accountSelected == onlyAccount }
        vm.onIntent(AddTransactionIntent.OnAmountChange("8540"))
        vm.onIntent(AddTransactionIntent.OnSave)
        composeRule.waitUntil { snackbarHostState.currentSnackbarData != null }

        vm.onIntent(AddTransactionIntent.OnSave)
        composeRule.waitUntil { vm.state.value.savedMonth != null }
        composeRule.waitForIdle()

        assertEquals(1, saves)
        assertNotNull(snackbarHostState.currentSnackbarData)
    }
}
