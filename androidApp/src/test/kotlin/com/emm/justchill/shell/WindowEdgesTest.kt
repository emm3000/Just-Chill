package com.emm.justchill.shell

import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.loan.CreateLoanUseCase
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanInsert
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionType
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val DAYS: Int = 14
private const val PAST_THE_END: Float = 10_000f
private val WINDOW_HEIGHT: Dp = 640.dp
private val GESTURE_BAR: Dp = 24.dp
private val THREE_BUTTONS: Dp = 48.dp
private val KEYBOARD: Dp = 280.dp
private val EDGE_OF_THE_BAR: Dp = 4.dp
private val NEAR_THE_BAR: Dp = 72.dp
private val GAP_UNDER_THE_BAR: Dp = 8.dp

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h640dp-mdpi")
class WindowEdgesTest {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    private val firstDay: SemanticsMatcher = hasText("Menú 1") and hasContentDescription("Gasto S/\u00A010.00")

    @Before
    fun openAMonthPastTheWindow() {
        runBlocking { fillAugust() }
        composeRule.activityRule.scenario.onActivity { activity ->
            activity.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        }
        composeRule.waitUntilDrawn(hasText("Gastaste", substring = true))
    }

    @Test
    fun `the bar floats over the gesture bar with the last row above it`() = floatsOver(GESTURE_BAR)

    @Test
    fun `the bar floats over the three buttons with the last row above it`() = floatsOver(THREE_BUTTONS)

    @Test
    fun `the last account of Resumen ends above the bar`() = endsAboveTheBar("Resumen", rowsNamed = "Cuenta")

    @Test
    fun `the last person of Deudas ends above the bar`() = endsAboveTheBar("Deudas", rowsNamed = "Ana")

    @Test
    fun `a tap on the edge of the bar does not reach the row under it`() {
        val bar: DpRect = composeRule.tab("Inicio").getUnclippedBoundsInRoot()

        composeRule.onRoot().performTouchInput {
            click(Offset(x = (bar.left - EDGE_OF_THE_BAR).toPx(), y = ((bar.top + bar.bottom) / 2).toPx()))
        }

        composeRule.tab("Inicio").assertIsSelected()
    }

    @Test
    fun `the bar leaves while the keyboard is open`() {
        give(WindowInsetsCompat.Type.ime(), KEYBOARD)
        composeRule.tab("Inicio").assertDoesNotExist()

        give(WindowInsetsCompat.Type.ime(), 0.dp)

        composeRule.tab("Inicio").assertExists()
    }

    @Test
    fun `the results of a search reach the edge of the keyboard`() {
        composeRule.onNodeWithContentDescription("Buscar").performClick()
        composeRule.waitUntilDrawn(hasSetTextAction())
        composeRule.onNode(hasSetTextAction()).performTextInput("Menú")
        composeRule.waitUntilDrawn(movementRow("Menú 14"))

        give(WindowInsetsCompat.Type.ime(), KEYBOARD)

        val results: DpRect = composeRule.onNode(hasScrollToNodeAction()).getUnclippedBoundsInRoot()
        assertEquals(WINDOW_HEIGHT - KEYBOARD, results.bottom)
    }

    private fun floatsOver(systemBar: Dp) {
        give(WindowInsetsCompat.Type.navigationBars(), systemBar)
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(firstDay)
        composeRule.onNode(hasScrollToNodeAction())
            .performSemanticsAction(SemanticsActions.ScrollBy) { scrollBy -> assertTrue(scrollBy(0f, PAST_THE_END)) }
        composeRule.waitForIdle()

        val bar: DpRect = composeRule.tab("Inicio").getUnclippedBoundsInRoot()
        val last: DpRect = composeRule.onNode(firstDay).getUnclippedBoundsInRoot()
        assertEquals(WINDOW_HEIGHT - systemBar - GAP_UNDER_THE_BAR, bar.bottom)
        assertTrue(last.bottom <= bar.top, "$last is under $bar")
    }

    private fun endsAboveTheBar(place: String, rowsNamed: String) {
        composeRule.tab(place).performClick()
        composeRule.waitUntilDrawn(hasText(rowsNamed, substring = true))
        composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .performSemanticsAction(SemanticsActions.ScrollBy) { scrollBy -> assertTrue(scrollBy(0f, PAST_THE_END)) }
        composeRule.waitForIdle()

        val bar: DpRect = composeRule.tab(place).getUnclippedBoundsInRoot()
        val rows: SemanticsNodeInteractionCollection = composeRule.onAllNodes(hasText(rowsNamed, substring = true))
        val lastBottom: Dp = List(rows.fetchSemanticsNodes().size) { row: Int -> rows[row] }
            .maxOf { row: SemanticsNodeInteraction -> row.getUnclippedBoundsInRoot().bottom }
        assertTrue(lastBottom in bar.top - NEAR_THE_BAR..bar.top, "$place ends at $lastBottom, the bar is $bar")
    }

    private fun give(type: Int, height: Dp) {
        val pixels: Int = (height.value * composeRule.density.density).roundToInt()
        val insets: WindowInsetsCompat = WindowInsetsCompat.Builder()
            .setInsets(type, Insets.of(0, 0, 0, pixels))
            .setVisible(type, pixels > 0)
            .build()
        composeRule.activityRule.scenario.onActivity { activity ->
            val window: View = activity.window.decorView
            val _: WindowInsetsCompat = ViewCompat.dispatchApplyWindowInsets(window, insets)
        }
        composeRule.waitForIdle()
    }

    private suspend fun fillAugust() {
        (1..DAYS).forEach { day: Int ->
            val account = AccountUpsert(AccountId("account-$day"), "Cuenta $day")
            host.get<AccountRepository>().create(account)
            host.get<TransactionRepository>().create(
                TransactionId("menu-$day"),
                TransactionInsert(
                    type = TransactionType.Spend,
                    amount = Money(1_000L),
                    description = "Menú $day",
                    categoryId = null,
                    occurredAt = LocalDateTime(2026, Month.AUGUST, day, 13, 0),
                    accountId = account.accountId,
                ),
            )
            val _: Loan = host.get<CreateLoanUseCase>()(
                LoanId("loan-$day"),
                LoanInsert(
                    direction = LoanDirection.Lent,
                    personName = "Ana $day",
                    principal = Money(1_000L),
                    interestBps = 0,
                    note = "",
                    lentAt = LocalDateTime(2026, Month.AUGUST, 1, 9, 0),
                ),
            )
        }
    }
}
