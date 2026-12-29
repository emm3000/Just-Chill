package com.emm.justchill.shell

import androidx.activity.BackEventCompat
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val SHORT_WINDOW: Dp = 640.dp
private const val DAYS: Int = 14
private const val DEEP_DAY: Int = 5
private const val FIRST_DAY: Int = 1
private const val CLEAR_OF_THE_BAR: Float = 150f
private const val PAST_THE_END: Float = 10_000f

@RunWith(RobolectricTestRunner::class)
class MonthPagePlaceTest {

    @get:Rule(order = 0)
    val host = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var backDispatcher: OnBackPressedDispatcher

    @Before
    fun openAMonthScrolledDown() {
        runBlocking { fillAugust() }
        composeRule.setContent {
            backDispatcher = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
            KoinIsolatedContext(host.app) { AppNavHost(Modifier.requiredHeight(SHORT_WINDOW)) }
        }
        composeRule.waitUntilDrawn(hasText("Gastaste", substring = true))
        list().performScrollToNode(movementOf(DEEP_DAY))
        list().scrollBy(CLEAR_OF_THE_BAR)
        composeRule.waitForIdle()
        assertTrue(scrolled() > 0f, "the month did not scroll, so this proves nothing")
    }

    @Test
    fun `the month keeps its place after opening a movement and coming back`() {
        val place: Float = scrolled()

        composeRule.onNode(movementOf(DEEP_DAY)).performClick()
        composeRule.onNodeWithContentDescription("Volver").performClick()

        composeRule.onNode(movementOf(DEEP_DAY)).assertIsDisplayed()
        assertEquals(place, scrolled())
    }

    @Test
    fun `the month keeps its place after a visit to another tab`() {
        val place: Float = scrolled()

        composeRule.tab("Deudas").performClick()
        composeRule.tab("Inicio").performClick()

        composeRule.onNode(movementOf(DEEP_DAY)).assertIsDisplayed()
        assertEquals(place, scrolled())
    }

    @Test
    fun `a movement saved from a month scrolled down is on screen after the save`() {
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
        composeRule.onNodeWithContentDescription("5").performClick()
        composeRule.tapOnceDrawn(hasContentDescription("Guardar S/\u00A05.00 en Comida"))

        val dayOfTheSavedRow: SemanticsMatcher = isHeading() and hasText("Hoy")
        composeRule.waitUntilDrawn(dayOfTheSavedRow)
        composeRule.onNode(dayOfTheSavedRow).assertIsDisplayed()
        assertEquals(0f, scrolled())
    }

    @Test
    fun `the end of the month keeps its place after opening a movement and coming back`() {
        val place: DpRect = goToTheEnd()

        composeRule.onNode(movementOf(FIRST_DAY)).performClick()
        composeRule.onNodeWithContentDescription("Volver").performClick()

        assertEquals(place, lastRow())
    }

    @Test
    fun `the end of the month keeps its place after the add key and its close key`() {
        val place: DpRect = goToTheEnd()

        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        assertEquals(place, lastRow())
    }

    @Test
    fun `the end of the month is in its place under the back gesture`() {
        val place: DpRect = goToTheEnd()
        composeRule.onNode(movementOf(FIRST_DAY)).performClick()
        composeRule.waitForIdle()

        composeRule.runOnUiThread {
            backDispatcher.dispatchOnBackStarted(backAt(progress = 0f))
            backDispatcher.dispatchOnBackProgressed(backAt(progress = 0.5f))
        }
        composeRule.waitForIdle()
        assertEquals(place, lastRow())
        composeRule.runOnUiThread { backDispatcher.onBackPressed() }

        assertEquals(place, lastRow())
    }

    @Test
    fun `the last row of the month ends above the bar`() {
        val last: DpRect = goToTheEnd()

        val bar: DpRect = composeRule.tab("Inicio").getUnclippedBoundsInRoot()
        assertTrue(last.bottom <= bar.top, "$last is under $bar")
    }

    private fun SemanticsNodeInteraction.scrollBy(distance: Float) {
        performSemanticsAction(SemanticsActions.ScrollBy) { scrollBy -> assertTrue(scrollBy(0f, distance)) }
    }

    private fun goToTheEnd(): DpRect {
        list().performScrollToNode(movementOf(FIRST_DAY))
        list().scrollBy(PAST_THE_END)
        composeRule.waitForIdle()
        return lastRow()
    }

    private fun lastRow(): DpRect = composeRule
        .onNode(movementOf(FIRST_DAY) and hasContentDescription("Gasto S/\u00A010.00"))
        .getUnclippedBoundsInRoot()

    private fun backAt(progress: Float): BackEventCompat =
        BackEventCompat(touchX = 0f, touchY = 0f, progress = progress, swipeEdge = BackEventCompat.EDGE_LEFT)

    private suspend fun fillAugust() {
        val account = AccountUpsert(AccountId("yape"), "Yape")
        host.get<AccountRepository>().create(account)
        host.get<CategoryRepository>().create(
            CategoryUpsert(CategoryId("food"), "Comida", "food", "orange", CategoryType.Spend),
        )
        (1..DAYS).forEach { day: Int ->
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
        }
    }

    private fun movementOf(day: Int): SemanticsMatcher = movementRow("Menú $day")

    private fun list(): SemanticsNodeInteraction = composeRule.onNode(hasScrollToNodeAction())

    private fun scrolled(): Float =
        list().fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
}
