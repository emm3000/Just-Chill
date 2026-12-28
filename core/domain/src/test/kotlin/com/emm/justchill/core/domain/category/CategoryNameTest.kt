package com.emm.justchill.core.domain.category

import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CategoryNameTest {

    private val food: Category = category(id = "food", name = "Comida")
    private val coffee: Category = category(id = "coffee", name = "Café")
    private val sales: Category = category(id = "sales", name = "Ventas", type = CategoryType.Income)
    private val repository = FakeCategoryRepository(stored = listOf(food, coffee, sales))
    private val ids: UniqueIdProvider = object : UniqueIdProvider {
        override val id: String = "new"
    }
    private val createCategory = CreateCategoryUseCase(repository, ids)
    private val updateCategory = UpdateCategoryUseCase(repository)

    @Test
    fun `a new category cannot repeat a name of its type`() = runTest {
        assertEquals(ValidationCode.CategoryNameTaken, refusalOf { create("Comida") })
        assertNull(repository.lastCreated)
    }

    @Test
    fun `a name repeats whatever its case, accents or outer spaces`() = runTest {
        assertEquals(ValidationCode.CategoryNameTaken, refusalOf { create(" CAFE ") })
    }

    @Test
    fun `a name with ñ does not repeat one with n`() = runTest {
        repository.stored = listOf(category(id = "gray", name = "Cana"))

        create("Caña")

        assertEquals("Caña", repository.lastCreated?.name)
    }

    @Test
    fun `a name with ñ repeats itself whatever its case`() = runTest {
        repository.stored = listOf(category(id = "cane", name = "Caña"))

        assertEquals(ValidationCode.CategoryNameTaken, refusalOf { create("CAÑA") })
    }

    @Test
    fun `no new category takes the name of what has none`() = runTest {
        assertEquals(ValidationCode.CategoryNameReserved, refusalOf { create(" SIN CATEGORIA ") })
        assertNull(repository.lastCreated)
    }

    @Test
    fun `no edit takes the name of what has none`() = runTest {
        assertEquals(ValidationCode.CategoryNameReserved, refusalOf { rename(food, "Sin categoría") })
        assertNull(repository.lastUpdate)
    }

    @Test
    fun `a category already named like what has none can change its look`() = runTest {
        repository.stored = listOf(food.copy(name = "Sin categoría"))

        updateCategory(food.categoryId, CategoryUpdate(name = "Sin categoría", icon = "pizza", color = "red"))

        assertEquals("pizza", repository.lastUpdate?.icon)
    }

    @Test
    fun `a new category can take a name of the other type`() = runTest {
        create("Ventas")

        assertEquals("Ventas", repository.lastCreated?.name)
    }

    @Test
    fun `a name can be offered when creating it would be accepted`() {
        val taken: List<String> = listOf("Caña", "Café")

        assertTrue(canNameNewCategory("Cana", taken))
        assertFalse(canNameNewCategory(" cafe ", taken))
        assertFalse(canNameNewCategory("sin categoria", taken))
        assertFalse(canNameNewCategory("  ", taken))
    }

    @Test
    fun `an edit cannot repeat a name of its type`() = runTest {
        assertEquals(ValidationCode.CategoryNameTaken, refusalOf { rename(food, "café") })
        assertNull(repository.lastUpdate)
    }

    @Test
    fun `an edit can take a name of the other type`() = runTest {
        rename(food, "Ventas")

        assertEquals("Ventas", repository.lastUpdate?.name)
    }

    @Test
    fun `an edit can change only the case of its own name`() = runTest {
        rename(food, "COMIDA")

        assertEquals("COMIDA", repository.lastUpdate?.name)
    }

    @Test
    fun `a category that already shares its name can change its look`() = runTest {
        repository.stored = listOf(food, food.copy(categoryId = CategoryId("twin")))

        updateCategory(food.categoryId, CategoryUpdate(name = "Comida", icon = "pizza", color = "red"))

        assertEquals(CategoryUpdate(name = "Comida", icon = "pizza", color = "red"), repository.lastUpdate)
    }

    @Test
    fun `an edit saves the name without its outer spaces`() = runTest {
        rename(food, "  Almuerzos ")

        assertEquals("Almuerzos", repository.lastUpdate?.name)
    }

    @Test
    fun `a category that is no longer there cannot be edited`() = runTest {
        repository.stored = listOf(coffee)

        assertFailsWith<DomainException.NotFound> { rename(food, "Almuerzos") }
        assertNull(repository.lastUpdate)
    }

    @Test
    fun `names that cannot be read fail as a write`() = runTest {
        repository.isReadable = false

        assertFailsWith<DomainException.DatabaseError> { create("Mascotas") }
        assertFailsWith<DomainException.DatabaseError> { rename(food, "Almuerzos") }
    }

    private suspend fun create(name: String): Category =
        createCategory(name = name, icon = "pets", color = "teal", categoryType = CategoryType.Spend)

    private suspend fun rename(category: Category, name: String): Unit =
        updateCategory(category.categoryId, CategoryUpdate(name = name, icon = category.icon, color = category.color))

    private suspend fun refusalOf(write: suspend () -> Unit): ValidationCode =
        assertFailsWith<DomainException.ValidationError> { write() }.code

    private fun category(id: String, name: String, type: CategoryType = CategoryType.Spend): Category =
        Category(categoryId = CategoryId(id), name = name, icon = "food", color = "orange", categoryType = type)
}
