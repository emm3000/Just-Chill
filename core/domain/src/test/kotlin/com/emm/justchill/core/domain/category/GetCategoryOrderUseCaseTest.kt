package com.emm.justchill.core.domain.category

import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.MonthRange
import com.emm.justchill.core.domain.shared.YearMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class GetCategoryOrderUseCaseTest {

    private val lima: TimeZone = TimeZoneContext.System.get("America/Lima")
    private val december: YearMonth = YearMonth(2026, Month.DECEMBER)
    private val early: Instant = Instant.fromEpochMilliseconds(1_000L)
    private val late: Instant = Instant.fromEpochMilliseconds(1_001L)
    private val october: LocalDateTime = LocalDateTime(2026, Month.OCTOBER, 3, 12, 0)
    private val november: LocalDateTime = LocalDateTime(2026, Month.NOVEMBER, 3, 12, 0)

    @Test
    fun `the category used most comes first`() = runTest {
        assertOrder(
            listOf("Ropa", "Comida"),
            usage("Comida", timesUsed = 1, lastUsedAt = november),
            usage("Ropa", timesUsed = 2, lastUsedAt = october),
        )
    }

    @Test
    fun `a tie goes to the category used last`() = runTest {
        assertOrder(
            listOf("Ropa", "Comida"),
            usage("Comida", timesUsed = 2, lastUsedAt = october),
            usage("Ropa", timesUsed = 2, lastUsedAt = november),
        )
    }

    @Test
    fun `a category never used goes after one used once`() = runTest {
        assertOrder(
            listOf("Ropa", "Comida"),
            usage("Comida", createdAt = early),
            usage("Ropa", createdAt = late, timesUsed = 1, lastUsedAt = october),
        )
    }

    @Test
    fun `the categories never used go from the oldest to the newest`() = runTest {
        assertOrder(
            listOf("Ropa", "Comida"),
            usage("Comida", createdAt = late),
            usage("Ropa", createdAt = early),
        )
    }

    @Test
    fun `the categories created together go by name`() = runTest {
        assertOrder(
            listOf("comida", "Éxitos", "Ropa"),
            usage("Ropa"),
            usage("Éxitos"),
            usage("comida"),
        )
    }

    @Test
    fun `a use before the three months does not move a category`() = runTest {
        assertOrder(
            listOf("Ropa", "Comida"),
            usage("Comida", createdAt = late, lastSavedAt = late, latestMovementAt = october),
            usage("Ropa", createdAt = early),
        )
    }

    @Test
    fun `the last chip is the category of the movement saved last`() = runTest {
        val usages: Array<CategoryUsage> = arrayOf(
            usage("Comida", timesUsed = 3, lastUsedAt = october, lastSavedAt = early, latestMovementAt = october),
            usage("Mascotas", lastSavedAt = early, latestMovementAt = november),
            usage("Viajes", lastSavedAt = late, latestMovementAt = october),
        )

        assertEquals(listOf("Comida", "Viajes"), chipNames(2, *usages))
    }

    @Test
    fun `movements a restore wrote together leave the last chip to the one dated last`() = runTest {
        val usages: Array<CategoryUsage> = arrayOf(
            usage("Comida", timesUsed = 3, lastUsedAt = october, lastSavedAt = early, latestMovementAt = october),
            usage("Mascotas", lastSavedAt = early, latestMovementAt = october),
            usage("Viajes", lastSavedAt = early, latestMovementAt = november),
        )

        assertEquals(listOf("Comida", "Viajes"), chipNames(2, *usages))
    }

    @Test
    fun `a category where nothing was saved does not take the last chip`() = runTest {
        val usages: Array<CategoryUsage> = arrayOf(
            usage("Comida", timesUsed = 3, lastUsedAt = october, lastSavedAt = early, latestMovementAt = october),
            usage("Mascotas"),
            usage("Aseo", createdAt = early),
        )

        assertEquals(listOf("Comida", "Aseo"), chipNames(2, *usages))
    }

    @Test
    fun `the uses counted are those of the three months before this one`() = runTest {
        val repository = FakeCategoryUsageRepository()

        GetCategoryOrderUseCase(repository, lima)(CategoryType.Spend, december).first()

        assertEquals(MonthRange("2026-09-01", "2026-12-01"), repository.requestedMonths)
    }

    @Test
    fun `the three months cross the start of the year`() = runTest {
        val repository = FakeCategoryUsageRepository()

        GetCategoryOrderUseCase(repository, lima)(CategoryType.Spend, YearMonth(2027, Month.FEBRUARY)).first()

        assertEquals(MonthRange("2026-11-01", "2027-02-01"), repository.requestedMonths)
    }

    @Test
    fun `the month begins at the midnight of the reader`() = runTest {
        val repository = FakeCategoryUsageRepository()

        GetCategoryOrderUseCase(repository, lima)(CategoryType.Spend, december).first()

        assertEquals(Instant.parse("2026-12-01T05:00:00Z"), repository.requestedSavedBefore)
    }

    @Test
    fun `the categories are those of the type asked for`() = runTest {
        val repository = FakeCategoryUsageRepository()

        GetCategoryOrderUseCase(repository, lima)(CategoryType.Income, december).first()

        assertEquals(CategoryType.Income, repository.requestedType)
    }

    private suspend fun assertOrder(expectedNames: List<String>, vararg usages: CategoryUsage) {
        assertEquals(expectedNames, orderOf(*usages).categories.map(Category::name))
    }

    private suspend fun chipNames(chipCount: Int, vararg usages: CategoryUsage): List<String> =
        orderOf(*usages).chips(chipCount).map(Category::name)

    private suspend fun orderOf(vararg usages: CategoryUsage): CategoryOrder =
        GetCategoryOrderUseCase(FakeCategoryUsageRepository(*usages), lima)(CategoryType.Spend, december).first()

    private fun usage(
        name: String,
        createdAt: Instant = early,
        timesUsed: Int = 0,
        lastUsedAt: LocalDateTime? = null,
        lastSavedAt: Instant? = null,
        latestMovementAt: LocalDateTime? = null,
    ): CategoryUsage = CategoryUsage(
        category = Category(CategoryId(name), name, "food", "orange", CategoryType.Spend),
        createdAt = createdAt,
        timesUsed = timesUsed,
        lastUsedAt = lastUsedAt,
        lastSavedAt = lastSavedAt,
        latestMovementAt = latestMovementAt,
    )
}
