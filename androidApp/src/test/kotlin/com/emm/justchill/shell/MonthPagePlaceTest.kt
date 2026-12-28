package com.emm.justchill.shell

import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Dp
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

@RunWith(RobolectricTestRunner::class)
class MonthPagePlaceTest {

    @get:Rule(order = 0)
    val host = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Before
    fun openAMonthScrolledDown() {
        runBlocking { fillAugust() }
        composeRule.setContent {
            KoinIsolatedContext(host.app) { AppNavHost(Modifier.requiredHeight(SHORT_WINDOW)) }
        }
        composeRule.waitUntilDrawn(movementOf(DAYS))
        list().performScrollToNode(movementOf(DEEP_DAY))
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

        composeRule.tab("Cuentas").performClick()
        composeRule.tab("Movimientos").performClick()

        composeRule.onNode(movementOf(DEEP_DAY)).assertIsDisplayed()
        assertEquals(place, scrolled())
    }

    @Test
    fun `a movement saved from a month scrolled down is on screen after the save`() {
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
        composeRule.onNodeWithContentDescription("5").performClick()
        composeRule.tapOnceDrawn(hasContentDescription("Guardar S/\u00A05.00 en Comida"))

        val dayOfTheSavedRow: SemanticsMatcher = isHeading() and hasText("Hoy, sábado 15")
        composeRule.waitUntilDrawn(dayOfTheSavedRow)
        composeRule.onNode(dayOfTheSavedRow).assertIsDisplayed()
        assertEquals(0f, scrolled())
    }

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

    private fun movementOf(day: Int): SemanticsMatcher = hasContentDescription("Menú $day,", substring = true)

    private fun list(): SemanticsNodeInteraction = composeRule.onNode(hasScrollToNodeAction())

    private fun scrolled(): Float =
        list().fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
}
