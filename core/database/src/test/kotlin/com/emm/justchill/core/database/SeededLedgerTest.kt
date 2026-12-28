package com.emm.justchill.core.database

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import org.junit.After
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import kotlin.test.Test
import kotlin.test.assertEquals

private const val SEEDED_CATEGORIES: String = """
Comida | Spend | food | orange | 9d2a0c6e-9d3b-4a2e-9d71-1a3e8d5a6b02
Transporte | Spend | car | blue | a1b2c3d4-5f6a-4e9a-b1c2-3d4e5f6a7b06
Mercado | Spend | groceries | green | c3c1d0a2-8f12-4b9e-9a36-1c4d2f0b2f01
Salidas | Spend | party | pink | f31e1909-e932-43a7-a2fc-e0557451aac5
Casa | Spend | home | purple | 09c7773a-a191-42b2-9417-a9b995ab6f3d
Salud | Spend | hospital | red | 10b3cefe-2596-4d83-b7d3-78d0a635c23a
Servicios | Spend | utilities | yellow | a7b8c9d1-2e3f-4b4c-f5a6-b7c8d9e10c
Ropa | Spend | clothes | teal | 1ba72ee1-415e-4a08-bae4-a14a007a0da8
Estudios | Spend | education | brown | 75cb7353-7497-4654-a4d0-f1aa9f6cf791
Regalos | Spend | gift | pink | af82f121-30f3-4331-bb7f-c726f2a4af3c
Otros | Spend | wallet | gray | 22055941-7de6-43f4-97ed-0d0bcb305b39
Sueldo | Income | salary | green | e2f3a4b5-6c7d-4f8a-d9e1-f2a3b4c501
Ventas | Income | shopping | blue | 08aa808c-0165-4bdc-a15d-8b49a073dee0
Propinas | Income | tips | yellow | b9625963-dbb7-4c76-8393-e0bd15f12b3c
Otros | Income | wallet | gray | ee8698c7-5c11-419d-a6bb-0242e931c6b0
"""

@RunWith(RobolectricTestRunner::class)
class SeededLedgerTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val driver: SqlDriver = provideSqlDriver(context)
    private val database: JustChillDatabase = JustChillDatabase(driver)

    @After
    fun closeTheLedger() {
        driver.close()
    }

    @Test
    fun `a new ledger holds the categories of ADR 028 in their order`() {
        val rows: List<String> = seededCategories().map { row: Categories ->
            listOf(row.name, row.categoryType, row.icon, row.color, row.categoryId).joinToString(" | ")
        }

        assertEquals(SEEDED_CATEGORIES.trim().lines(), rows)
    }

    @Test
    fun `the seeded categories are written one millisecond apart`() {
        val instants: List<Long> = seededCategories().map(Categories::createdAt)

        assertEquals(List(14) { 1L }, instants.zipWithNext { earlier: Long, later: Long -> later - earlier })
    }

    @Test
    fun `a new ledger holds one account in cash`() {
        val accounts: List<List<String>> = database.accountsQueries.all().executeAsList()
            .map { row: Accounts -> listOf(row.accountId, row.name, row.type, row.currency) }

        assertEquals(listOf(listOf("ec1cf1d3-48e3-4237-9aa0-1dd9be3e6da3", "Efectivo", "Cash", "PEN")), accounts)
    }

    private fun seededCategories(): List<Categories> =
        database.categoriesQueries.all().executeAsList().sortedBy(Categories::createdAt)
}
