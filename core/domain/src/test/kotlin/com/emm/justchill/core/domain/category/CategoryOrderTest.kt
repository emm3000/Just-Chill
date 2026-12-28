package com.emm.justchill.core.domain.category

import com.emm.justchill.core.domain.shared.CategoryId
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CategoryOrderTest {

    private val food: Category = spendCategory("Comida")
    private val transport: Category = spendCategory("Transporte")
    private val groceries: Category = spendCategory("Mercado")
    private val travel: Category = spendCategory("Viajes")
    private val pets: Category = spendCategory("Mascotas")
    private val categories: List<Category> = listOf(food, transport, groceries, travel, pets)

    @Test
    fun `the last chip is the category saved last among those without a chip`() {
        val order = CategoryOrder(categories, lastSavedFirst = listOf(pets, travel))

        assertEquals(listOf(food, transport, pets), order.chips(3))
    }

    @Test
    fun `a movement saved with a steady chip leaves the last chip in its place`() {
        val order = CategoryOrder(categories, lastSavedFirst = listOf(food, pets))

        assertEquals(listOf(food, transport, pets), order.chips(3))
    }

    @Test
    fun `the category next in the order takes the last chip back once a movement is saved in it`() {
        val order = CategoryOrder(categories, lastSavedFirst = listOf(groceries, pets))

        assertEquals(listOf(food, transport, groceries), order.chips(3))
    }

    @Test
    fun `the last chip follows the order while every movement has a steady chip`() {
        val order = CategoryOrder(categories, lastSavedFirst = listOf(food))

        assertEquals(listOf(food, transport, groceries), order.chips(3))
    }

    @Test
    fun `every category keeps its place when there is a chip for each`() {
        val order = CategoryOrder(categories, lastSavedFirst = listOf(food))

        assertEquals(categories, order.chips(5))
    }

    @Test
    fun `one chip too few leaves out the category that was not saved last`() {
        val order = CategoryOrder(categories, lastSavedFirst = listOf(pets))

        assertEquals(listOf(food, transport, groceries, pets), order.chips(4))
    }

    @Test
    fun `more chips than categories shows each category once`() {
        val order = CategoryOrder(categories, lastSavedFirst = listOf(pets))

        assertEquals(categories, order.chips(6))
    }

    @Test
    fun `a single chip is the category saved last`() {
        val order = CategoryOrder(categories, lastSavedFirst = listOf(travel, food))

        assertEquals(listOf(travel), order.chips(1))
    }

    @Test
    fun `no room for a chip is refused`() {
        val order = CategoryOrder(categories, lastSavedFirst = emptyList())

        assertFailsWith<IllegalArgumentException> { order.chips(0) }
    }

    private fun spendCategory(name: String): Category =
        Category(CategoryId(name), name, "food", "orange", CategoryType.Spend)
}
