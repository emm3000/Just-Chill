package com.emm.justchill.feature.report.components

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.format.CURRENCY_PREFIX
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.report.CategoryShare
import com.emm.justchill.feature.report.MonthlyBarItem
import com.emm.justchill.feature.report.ReportUiState
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReportBarsTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val phoneWidth: Dp = 360.dp

    private val november: MonthlyBarItem = month(name = "Noviembre", isCurrentMonth = false)

    private val december: MonthlyBarItem = month(name = "Diciembre", isCurrentMonth = true)

    @Test
    fun `a spend bar speaks its month and what was spent`() {
        render { MonthlyAmountSection(items = listOf(november, december), type = TransactionType.Spend) }

        composeRule.onNodeWithContentDescription("Noviembre: gastaste ${CURRENCY_PREFIX}1,490").assertExists()
    }

    @Test
    fun `the current month says so in words, not only in its colour`() {
        render { MonthlyAmountSection(items = listOf(november, december), type = TransactionType.Income) }

        composeRule
            .onNodeWithContentDescription("Diciembre, mes actual: recibiste ${CURRENCY_PREFIX}3,200")
            .assertExists()
    }

    @Test
    fun `a month's bar is one item, with no loose label or value`() {
        render { MonthlyAmountSection(items = listOf(november), type = TransactionType.Spend) }

        looseTexts("Nov", "1,490").forEach { nodes -> nodes.assertCountEquals(0) }
    }

    @Test
    fun `amounts too wide for a column move to rows that speak the same`() {
        val wideMonths: List<MonthlyBarItem> = List(
            6,
        ) { december.copy(expenseFormatted = "${CURRENCY_PREFIX}1,234,567") }
        render {
            MonthlyAmountSection(
                items = wideMonths,
                type = TransactionType.Spend,
                modifier = Modifier.width(phoneWidth),
            )
        }

        val spokenMonths: SemanticsNodeInteractionCollection = composeRule.onAllNodes(
            hasContentDescription("Diciembre, mes actual: gastaste ${CURRENCY_PREFIX}1,234,567"),
        )
        spokenMonths.assertCountEquals(6)
        assertTrue(spokenMonths[1].getUnclippedBoundsInRoot().top > spokenMonths[0].getUnclippedBoundsInRoot().top)
        looseTexts("Dic", "${CURRENCY_PREFIX}1,234,567").forEach { nodes -> nodes.assertCountEquals(0) }
    }

    @Test
    fun `a pair of bars speaks what came in and what went out`() {
        render {
            IncomeVsSpendSection(
                items = listOf(november),
                averageIncomeFormatted = "${CURRENCY_PREFIX}3,080",
                averageExpenseFormatted = "${CURRENCY_PREFIX}1,388",
            )
        }

        composeRule
            .onNodeWithContentDescription("Noviembre: entró ${CURRENCY_PREFIX}3,200, salió ${CURRENCY_PREFIX}1,490")
            .assertExists()
    }

    @Test
    fun `a category's bar is one item that speaks its name, amount and share`() {
        val share: CategoryShare = CategoryShare(
            categoryId = "cat-1",
            name = "Comida",
            amountFormatted = "${CURRENCY_PREFIX}399",
            percentage = 31,
            colorKey = "red",
        )
        render { CategorySection(shares = listOf(share)) }

        composeRule
            .onNodeWithContentDescription("Comida: ${CURRENCY_PREFIX}399, 31 por ciento del total")
            .assertExists()
        looseTexts("Comida", "31%", "${CURRENCY_PREFIX}399").forEach { nodes -> nodes.assertCountEquals(0) }
    }

    @Test
    fun `a category's bar fills the share its percentage says, even for the largest one`() {
        val largest: CategoryShare = CategoryShare("cat-1", "Casa", "${CURRENCY_PREFIX}462", 35, "blue")
        val second: CategoryShare = CategoryShare("cat-2", "Comida", "${CURRENCY_PREFIX}399", 31, "red")

        assertEquals(listOf(0.35f, 0.31f), listOf(largest, second).toBarRowItems().map(BarRowItem::fraction))
    }

    @Test
    fun `a month that has not loaded draws no callout`() {
        render {
            MonthContent(
                state = ReportUiState(month = YearMonth(2026, Month.DECEMBER)),
                onIntent = {},
                onAddTransaction = {},
            )
        }

        composeRule.onAllNodes(hasText("Gastaste", substring = true)).assertCountEquals(0)
    }

    private fun looseTexts(vararg texts: String): List<SemanticsNodeInteractionCollection> =
        texts.map { text -> composeRule.onAllNodes(hasText(text)) }

    private fun render(content: @Composable () -> Unit) {
        composeRule.setContent { EmmTheme { content() } }
    }

    private fun month(name: String, isCurrentMonth: Boolean): MonthlyBarItem = MonthlyBarItem(
        monthName = name,
        monthShortLabel = name.take(3),
        isCurrentMonth = isCurrentMonth,
        incomeAmount = 3_200_00L,
        expenseAmount = 1_490_00L,
        incomeFormatted = "${CURRENCY_PREFIX}3,200",
        expenseFormatted = "${CURRENCY_PREFIX}1,490",
    )
}
