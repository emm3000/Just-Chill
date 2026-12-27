package com.emm.justchill.feature.transaction.list

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.presentation.format.CURRENCY_PREFIX
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals

class CategoryGroupTest {

    private val today: LocalDate = LocalDate(2026, 8, 10)
    private val august: YearMonth = YearMonth(2026, Month.AUGUST)
    private val foodSpend: Category = categoryFixture("food", name = "Comida")
    private val foodIncome: Category = categoryFixture("food-income", name = "Comida", type = CategoryType.Income)

    @Test
    fun `the subtotal adds up every movement of the category`() {
        val groups: List<CategoryGroup> = groupsOf(
            spend("t-1", 500L, foodSpend),
            spend("t-2", 250L, foodSpend, day = 3),
        )

        assertEquals(listOf(Money(750L)), groups.map(CategoryGroup::subtotal))
    }

    @Test
    fun `an income and a spend of the same category name never add up`() {
        val groups: List<CategoryGroup> = groupsOf(
            spend("t-1", 500L, foodSpend),
            income("t-2", 900L, foodIncome),
        )

        assertEquals(
            listOf(
                Triple("Comida", TransactionType.Spend, Money(500L)),
                Triple("Comida", TransactionType.Income, Money(900L)),
            ),
            groups.map { group: CategoryGroup -> Triple(group.name, group.key.type, group.subtotal) },
        )
    }

    @Test
    fun `two categories of the same name and type stay apart`() {
        val groups: List<CategoryGroup> = groupsOf(
            spend("t-1", 500L, foodSpend),
            spend("t-2", 400L, categoryFixture("food-2", name = "Comida")),
        )

        assertEquals(listOf(Money(500L), Money(400L)), groups.map(CategoryGroup::subtotal))
    }

    @Test
    fun `movements without a category are the group Sin categoría of their type`() {
        val groups: List<CategoryGroup> = groupsOf(spend("t-1", 500L), income("t-2", 900L), spend("t-3", 100L))

        assertEquals(
            listOf("Sin categoría" to Money(600L), "Sin categoría" to Money(900L)),
            groups.map { group: CategoryGroup -> group.name to group.subtotal },
        )
    }

    @Test
    fun `spend comes before income however large the income`() {
        val groups: List<CategoryGroup> = groupsOf(income("t-1", 900_000L), spend("t-2", 1L))

        assertEquals(
            listOf(TransactionType.Spend, TransactionType.Income),
            groups.map { group: CategoryGroup -> group.key.type },
        )
    }

    @Test
    fun `the largest subtotal comes first`() {
        val groups: List<CategoryGroup> = groupsOf(
            spend("t-1", 100L, categoryFixture("a")),
            spend("t-2", 300L, categoryFixture("b")),
            spend("t-3", 200L),
        )

        assertEquals(listOf("b", "Sin categoría", "a"), groups.map(CategoryGroup::name))
    }

    @Test
    fun `equal subtotals are ordered by name`() {
        val groups: List<CategoryGroup> = groupsOf(
            spend("t-1", 100L, categoryFixture("Ropa")),
            spend("t-2", 100L, categoryFixture("Agua")),
        )

        assertEquals(listOf("Agua", "Ropa"), groups.map(CategoryGroup::name))
    }

    @Test
    fun `a day inside a category adds up only that category`() {
        val groups: List<CategoryGroup> = groupsOf(
            spend("t-1", 500L, foodSpend),
            spend("t-2", 100L, categoryFixture("taxi")),
        )

        val dayTotals: List<Money?> = groups.map { group: CategoryGroup -> group.days.single().spendTotal }

        assertEquals(listOf<Money?>(Money(500L), Money(100L)), dayTotals)
    }

    @Test
    fun `each group is spoken with its type beside its signed subtotal`() {
        val groups: List<CategoryGroup> = groupsOf(spend("t-1", 500L, foodSpend), income("t-2", 900L, foodIncome))

        assertEquals(
            listOf("Comida, Gasto −${CURRENCY_PREFIX}5.00", "Comida, Ingreso +${CURRENCY_PREFIX}9.00"),
            groups.map(CategoryGroup::spokenSummary),
        )
    }

    private fun groupsOf(vararg transactions: TransactionWithCategory): List<CategoryGroup> =
        transactions.toList().toCategoryGroups(today)

    private fun spend(id: String, cents: Long, category: Category? = null, day: Int = 5): TransactionWithCategory =
        transactionFixture(id, TransactionType.Spend, cents, august, day, category)

    private fun income(id: String, cents: Long, category: Category? = null): TransactionWithCategory =
        transactionFixture(id, TransactionType.Income, cents, august, category = category)
}
