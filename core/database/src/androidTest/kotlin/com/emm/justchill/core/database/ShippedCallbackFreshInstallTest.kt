package com.emm.justchill.core.database

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

@RunWith(AndroidJUnit4::class)
class ShippedCallbackFreshInstallTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val databaseName: String = "fresh-${UUID.randomUUID()}.db"

    private lateinit var driver: AndroidSqliteDriver
    private lateinit var database: JustChillDatabase

    @Before
    fun setUp() {
        driver = AndroidSqliteDriver(
            schema = JustChillDatabase.Schema,
            context = context,
            name = databaseName,
            callback = installedDatabaseCallback(),
        )
        database = JustChillDatabase(driver)
    }

    @After
    fun tearDown() {
        driver.close()
        context.deleteDatabase(databaseName)
    }

    @Test
    fun a_fresh_database_holds_the_default_categories() {
        val defaults: List<Categories> = database.categoriesQueries.all().executeAsList().filter(Categories::isDefault)

        val namesByType: Map<String, Set<String>> = defaults
            .groupBy(Categories::categoryType)
            .mapValues { (_, categories: List<Categories>) -> categories.map(Categories::name).toSet() }
        assertEquals(mapOf("Spend" to SPEND_NAMES, "Income" to INCOME_NAMES), namesByType)
        assertEquals(SPEND_NAMES.size + INCOME_NAMES.size, defaults.size)
    }

    @Test
    fun a_fresh_database_refuses_a_movement_without_its_account() {
        assertFailsWith<SQLiteConstraintException> {
            database.transactionsQueries.insert(
                transactionId = "T1",
                type = "Spend",
                amount = 1_000L,
                description = "",
                occurredAt = "2026-08-10T12:00:00",
                categoryId = null,
                accountId = "missing",
                createdAt = 3_000L,
                updatedAt = 3_000L,
            )
        }
    }

    private companion object {
        val SPEND_NAMES: Set<String> = setOf(
            "Supermercado",
            "Restaurantes",
            "Comida rápida",
            "Café",
            "Bar",
            "Transporte",
            "Taxi",
            "Transporte público",
            "Gasolina",
            "Estacionamiento",
            "Alquiler",
            "Servicios básicos",
            "Internet",
            "Reparaciones del hogar",
            "Limpieza",
            "Tarjeta de crédito",
        )
        val INCOME_NAMES: Set<String> = setOf(
            "Sueldo",
            "Freelance",
            "Inversiones",
            "Ahorros",
            "Ventas",
            "Propinas",
            "Otros",
        )
    }
}
