package com.emm.justchill.shell

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.PersonBalanceRepository
import com.emm.justchill.core.domain.loan.PersonBalanceStatus
import com.emm.justchill.core.domain.loan.PersonLoansRepository
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.testing.FakePersonBalanceRepository
import com.emm.justchill.core.testing.FakePersonLoansRepository
import com.emm.justchill.core.testing.failedRead
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private const val LONGER_THAN_THE_RETRIES_MILLIS: Long = 10_000L

@RunWith(RobolectricTestRunner::class)
class UnreadableLoansTest {

    private val lentToAna: DirectedPersonBalance = DirectedPersonBalance(
        personKey = "ana",
        personName = "Ana",
        direction = LoanDirection.Lent,
        status = PersonBalanceStatus.Open(Money(20_000L), since = LocalDate(2026, Month.AUGUST, 3)),
    )

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            factory<PersonBalanceRepository> { FakePersonBalanceRepository { flowOf(listOf(lentToAna)) } }
            factory<PersonLoansRepository> { FakePersonLoansRepository { failedRead() } }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `a person's page that cannot be read still names the person`() {
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.openDeudas()

        composeRule.tapOnceDrawn(hasContentDescription("te debe", substring = true))

        composeRule.waitUntil(timeoutMillis = LONGER_THAN_THE_RETRIES_MILLIS) {
            composeRule.onAllNodesWithText("No pudimos leer estas deudas").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Ana").assertIsDisplayed()
    }
}
