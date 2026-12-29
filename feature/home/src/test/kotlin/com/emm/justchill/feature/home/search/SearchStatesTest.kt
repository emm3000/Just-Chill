package com.emm.justchill.feature.home.search

import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performScrollToNode
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.home.ReadFailure
import com.emm.justchill.feature.home.assertShownWithNoTextCut
import com.emm.justchill.feature.home.december
import com.emm.justchill.feature.home.income
import com.emm.justchill.feature.home.november
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

private const val LARGEST_CENTS: Long = 999_999_999L

@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi", fontScale = 1.3f)
class SearchStatesTest(private val theme: String) {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val word: TransactionFilter = TransactionFilter(query = "taxi")
    private val everyFilter: TransactionFilter = TransactionFilter(
        query = "gimnasio",
        categoryIds = setOf(CategoryId("car"), CategoryId("food")),
        minAmount = Money(1_050L),
        maxAmount = Money(5_000L),
    )

    @Test
    fun `nothing asked is whole`() {
        render(SearchUiState())

        assertWhole(
            "Buscar",
            "Categoría",
            "Monto",
            "Busca en todos tus meses",
            "Escribe una palabra o un monto, o elige una categoría.",
        )
    }

    @Test
    fun `reading is whole`() {
        render(SearchUiState(filter = word))

        assertWhole("Categoría", "Monto")
    }

    @Test
    fun `spending found in two months is whole`() {
        render(
            searchState(
                word,
                taxi(december(27), 1_250L),
                taxi(december(22), 1_800L),
                taxi(november(6), 2_600L, note = "Taxi al aeropuerto"),
            ),
        )

        assertWhole(
            "3 movimientos, S/\u00A056.50",
            "Diciembre, 2 movimientos",
            "S/\u00A030.50",
            "Martes 22\u00A0· Transporte\u00A0· Efectivo",
            "Noviembre, 1 movimiento",
            "Taxi al aeropuerto",
        )
    }

    @Test
    fun `income alone is whole`() {
        render(searchState(TransactionFilter(query = "sueldo"), income(december(3), 320_000L)))

        assertWhole("1 movimiento, +S/\u00A03,200.00", "Diciembre, 1 movimiento", "+S/\u00A03,200.00")
    }

    @Test
    fun `the largest amounts of both kinds are whole`() {
        render(searchState(word, taxi(december(27), LARGEST_CENTS), income(december(3), LARGEST_CENTS)))

        assertWhole(
            "2 movimientos",
            "Gastaste S/\u00A09,999,999.99",
            "Entró +S/\u00A09,999,999.99",
            "Diciembre, 2 movimientos",
        )
    }

    @Test
    fun `past the limit is whole`() {
        val lastYear: Array<TransactionWithCategory> =
            Array(12) { day: Int -> taxi(LocalDate(2025, Month.NOVEMBER, 28 - day), 100L) }
        render(searchState(word, *lastYear, leftOut = LocalDate(2025, Month.NOVEMBER, 16)))

        assertWhole(
            "Solo cuenta los 200 movimientos más recientes.",
            "Noviembre 2025, los 12 más recientes",
        )
    }

    @Test
    fun `nothing found with a word is whole`() {
        render(searchState(TransactionFilter(query = "gimnasio")))

        assertWhole("Nada con «gimnasio»", "Prueba con otra palabra o con el monto exacto.")
    }

    @Test
    fun `nothing found with every filter is whole`() {
        render(searchState(everyFilter))

        assertWhole(
            "2 categorías",
            "S/\u00A010.50 a S/\u00A050",
            "Nada con «gimnasio» en 2 categorías entre S/\u00A010.50 y S/\u00A050",
            "Prueba con otra palabra o busca en todas las categorías y todos los montos.",
            "Quitar los filtros",
        )
    }

    @Test
    fun `the longest range in the chip is whole`() {
        render(
            searchState(
                everyFilter.copy(minAmount = Money(LARGEST_CENTS - 1), maxAmount = Money(LARGEST_CENTS)),
            ),
        )

        assertWhole("S/\u00A09,999,999.98 a S/\u00A09,999,999.99")
    }

    @Test
    fun `a failure is whole`() {
        render(SearchUiState(filter = word, lastFailure = FailedSearch(word, ReadFailure())))

        assertWhole("No pudimos buscar en tus movimientos", "Reintentar")
    }

    @Test
    fun `a failure over results is whole`() {
        val read: SearchUiState = searchState(word, taxi(december(27), 1_250L))
        render(read.copy(lastFailure = FailedSearch(word, ReadFailure())))

        assertWhole("Reintentar", "1 movimiento, S/\u00A012.50")
    }

    @Test
    fun `the sheet of categories is whole`() {
        render(searchState(everyFilter).copy(openSheet = SearchSheet.Categories))

        assertWhole("Categorías", "Gastos", "Transporte", "Quitar", "Listo", "Ingresos", "Sueldo")
    }

    @Test
    fun `the sheet of categories that could not be read is whole`() {
        render(
            SearchUiState(
                categories = SearchCategories.Unreadable(ReadFailure()),
                openSheet = SearchSheet.Categories,
            ),
        )

        assertWhole("No pudimos leer tus categorías", "Reintentar", "Listo")
    }

    @Test
    fun `the sheet of amounts is whole`() {
        render(
            SearchUiState(
                openSheet = SearchSheet.Amounts(
                    TypedAmountRange().withSmallest("9999999.98").withLargest("9999999.99"),
                ),
            ),
        )

        assertWhole("Monto", "Desde", "Hasta", "Quitar", "Listo")
    }

    @Test
    fun `the empty sheet of amounts is whole`() {
        render(SearchUiState(openSheet = SearchSheet.Amounts(TypedAmountRange())))

        assertWhole("Sin\u00A0mínimo", "Sin\u00A0máximo", "Listo")
    }

    private fun assertWhole(vararg expected: String) {
        expected.forEach { text: String ->
            scrollTo(text)
            composeRule.assertShownWithNoTextCut(text)
        }
    }

    private fun scrollTo(text: String) {
        val lists: SemanticsNodeInteractionCollection =
            composeRule.onAllNodes(hasScrollToNodeAction(), useUnmergedTree = true)
        val isComposed: Boolean = composeRule.onAllNodesWithText(text, useUnmergedTree = true)
            .fetchSemanticsNodes()
            .isNotEmpty()
        if (isComposed || lists.fetchSemanticsNodes().isEmpty()) return

        lists.onLast().performScrollToNode(hasText(text))
    }

    private fun render(state: SearchUiState) {
        composeRule.setContent {
            EmmTheme(isDark = theme == DARK) {
                SearchScreen(state = state, onIntent = {}, onBack = {}, onOpenTransaction = {})
            }
        }
        composeRule.waitForIdle()
    }

    companion object {
        private const val DARK: String = "Oscuro"
        private const val LIGHT: String = "Claro"

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes(): List<String> = listOf(DARK, LIGHT)
    }
}
