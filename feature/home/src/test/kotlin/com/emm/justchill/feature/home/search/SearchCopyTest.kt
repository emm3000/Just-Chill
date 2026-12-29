package com.emm.justchill.feature.home.search

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.TransactionFilter
import com.emm.justchill.core.presentation.category.toSelectable
import com.emm.justchill.feature.home.foodCategory
import kotlin.test.Test
import kotlin.test.assertEquals

private const val TEN: String = "S/\u00A010"
private const val FIFTY: String = "S/\u00A050"

class SearchCopyTest {

    private val word: TransactionFilter = TransactionFilter(query = "gimnasio")
    private val range: TransactionFilter = TransactionFilter(minAmount = Money(1_000L), maxAmount = Money(5_000L))

    @Test
    fun `the chip of amounts names its ends`() {
        val labels: List<String> = listOf(
            TransactionFilter.None,
            range,
            range.copy(maxAmount = null),
            range.copy(minAmount = null),
            range.copy(maxAmount = Money(1_000L)),
        ).map(TransactionFilter::amountsChipLabel)

        assertEquals(listOf("Monto", "$TEN a $FIFTY", "Desde $TEN", "Hasta $FIFTY", TEN), labels)
    }

    @Test
    fun `an end shows its cents only when it has some`() {
        assertEquals("Desde S/\u00A010.50", TransactionFilter(minAmount = Money(1_050L)).amountsChipLabel())
    }

    @Test
    fun `the chip of categories names one`() {
        assertEquals("Transporte", categoriesChipLabel(listOf(carCategory.toSelectable())))
    }

    @Test
    fun `the chip of categories counts several`() {
        assertEquals("2 categorías", categoriesChipLabel(listOf(carCategory, foodCategory).map(Category::toSelectable)))
    }

    @Test
    fun `nothing found with a word offers no filter to quit`() {
        assertEquals(
            SearchPage.NothingFound(
                title = "Nada con «gimnasio»",
                hint = "Prueba con otra palabra o con el monto exacto.",
                clearLabel = null,
                hasFailedRead = false,
            ),
            nothingFoundPage(word, chosen = emptyList(), hasFailedRead = false),
        )
    }

    @Test
    fun `nothing found with a word in a range names both`() {
        val page: SearchPage.NothingFound =
            nothingFoundPage(range.copy(query = "gimnasio"), chosen = emptyList(), hasFailedRead = false)

        assertEquals("Nada con «gimnasio» entre $TEN y $FIFTY", page.title)
        assertEquals("Prueba con otra palabra o busca en todos los montos.", page.hint)
        assertEquals("Quitar el filtro", page.clearLabel)
    }

    @Test
    fun `nothing found with everything on names it in order`() {
        val page: SearchPage.NothingFound = nothingFoundPage(
            asked = range.copy(query = "gimnasio", categoryIds = setOf(CategoryId("car"))),
            chosen = listOf(carCategory.toSelectable()),
            hasFailedRead = false,
        )

        assertEquals("Nada con «gimnasio» en Transporte entre $TEN y $FIFTY", page.title)
        assertEquals("Prueba con otra palabra o busca en todas las categorías y todos los montos.", page.hint)
        assertEquals("Quitar los filtros", page.clearLabel)
    }

    @Test
    fun `nothing found without a word does not speak of one`() {
        val page: SearchPage.NothingFound =
            nothingFoundPage(range.copy(maxAmount = null), chosen = emptyList(), hasFailedRead = false)

        assertEquals("Nada desde $TEN", page.title)
        assertEquals("Busca en todos los montos.", page.hint)
    }

    @Test
    fun `nothing found under an open end names the other`() {
        assertEquals("Nada hasta $FIFTY", titleOf(range.copy(minAmount = null)))
    }

    @Test
    fun `nothing found with equal ends names one amount`() {
        assertEquals("Nada de $TEN", titleOf(range.copy(maxAmount = Money(1_000L))))
    }

    @Test
    fun `income is told in words`() {
        assertEquals(
            "2 movimientos, entró S/\u00A06,400.00",
            FoundTotals(count = 2, spend = null, income = Money(640_000L)).spokenText,
        )
    }

    @Test
    fun `spending and income are told one after the other`() {
        assertEquals(
            "3 movimientos, gastaste S/\u00A020.00, entró S/\u00A06,400.00",
            FoundTotals(count = 3, spend = Money(2_000L), income = Money(640_000L)).spokenText,
        )
    }

    private fun titleOf(filter: TransactionFilter): String =
        nothingFoundPage(filter, chosen = emptyList(), hasFailedRead = false).title
}
