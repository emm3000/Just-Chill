package com.emm.justchill.core.database

import app.cash.sqldelight.db.SqlDriver
import com.emm.justchill.core.presentation.category.AppIconCatalog
import com.emm.justchill.core.presentation.category.CategoryIcon
import com.emm.justchill.core.presentation.category.selectableColorIds
import org.junit.After
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class SeededCategoryLooksTest {

    private val driver: SqlDriver = provideSqlDriver(RuntimeEnvironment.getApplication())
    private val seeded: List<Categories> = JustChillDatabase(driver).categoriesQueries.all().executeAsList()

    @After
    fun closeTheLedger() {
        driver.close()
    }

    @Test
    fun `every seeded icon is in the catalog`() {
        val catalogIds: Set<String> = AppIconCatalog.catalog.map(CategoryIcon::id).toSet()

        assertEquals(emptyList(), seeded.map(Categories::icon).filterNot(catalogIds::contains))
    }

    @Test
    fun `every seeded colour can be picked`() {
        assertEquals(emptyList(), seeded.map(Categories::color).filterNot(selectableColorIds::contains))
    }
}
