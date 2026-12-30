package com.emm.justchill.core.backup

import app.cash.sqldelight.db.SqlDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.backup.SqlDelightSnapshotStore
import com.emm.justchill.core.domain.shared.backup.ImportStats
import com.emm.justchill.core.inMemorySqliteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

class BackupV1CompatibilityTest {

    private lateinit var driver: SqlDriver
    private lateinit var db: JustChillDatabase
    private lateinit var repository: FileCopies

    @Before
    fun setUp() {
        driver = inMemorySqliteDriver()
        JustChillDatabase.Schema.create(driver)
        driver.execute(null, "PRAGMA foreign_keys=ON", 0)
        db = JustChillDatabase(driver)
        repository = FileCopies(
            SqlDelightSnapshotStore(
                ledger = LedgerDatabase(db, Dispatchers.Unconfined),
                clock = object : Clock {
                    override fun now(): Instant = Instant.parse("2026-08-11T15:04:05Z")
                },
            ),
        )
    }

    @After
    fun tearDown() {
        driver.close()
    }

    @Test
    fun `a version 1 file still restores everything it carries`() = runTest {
        val stats: ImportStats = repository.restore(V1_BACKUP)

        assertEquals(
            ImportStats(
                accounts = 1,
                categories = 2,
                transactions = 3,
                recurring = 0,
                loans = 0,
                loanPayments = 0,
                monthlyLimits = 0,
            ),
            stats,
        )
        assertEquals(1, db.accountsQueries.all().executeAsList().size)
        assertEquals(2, db.categoriesQueries.all().executeAsList().size)
        assertEquals(3, db.transactionsQueries.all().executeAsList().size)
    }

    @Test
    fun `a version 1 instant becomes the Lima wall clock it was recorded at`() = runTest {
        repository.restore(V1_BACKUP)

        val tx = db.transactionsQueries.find("tx-1").executeAsOne()
        assertEquals("2025-05-23T06:33:20", tx.occurredAt)
        assertEquals(450_000L, tx.amount)
        assertEquals("Sueldo mayo", tx.description)
        assertEquals("cat-income", tx.categoryId)
    }

    @Test
    fun `a version 1 midnight stays at midnight rather than sliding a day`() = runTest {
        repository.restore(V1_BACKUP)

        assertEquals("2025-05-23T00:00:00", db.transactionsQueries.find("tx-2").executeAsOne().occurredAt)
    }

    @Test
    fun `a version 1 transaction with no category restores uncategorized`() = runTest {
        repository.restore(V1_BACKUP)

        val tx = db.transactionsQueries.find("tx-3").executeAsOne()
        assertEquals(null, tx.categoryId)
        assertEquals("2025-05-24T10:20:00", tx.occurredAt)
    }

    internal companion object {

        const val V1_BACKUP = """
{
    "schemaVersion": 1,
    "exportedAt": 1748000000000,
    "appVersion": "2.4.0",
    "accounts": [
        {
            "accountId": "acc-1",
            "name": "BCP",
            "type": "Bank",
            "currency": "PEN"
        }
    ],
    "categories": [
        {
            "categoryId": "cat-income",
            "name": "Sueldo",
            "icon": "salary",
            "color": "green",
            "categoryType": "Income"
        },
        {
            "categoryId": "cat-spend",
            "name": "Comida",
            "icon": "food",
            "color": "red",
            "categoryType": "Spend"
        }
    ],
    "transactions": [
        {
            "transactionId": "tx-1",
            "type": "Income",
            "amountCents": 450000,
            "description": "Sueldo mayo",
            "date": 1748000000000,
            "accountId": "acc-1",
            "categoryId": "cat-income"
        },
        {
            "transactionId": "tx-2",
            "type": "Spend",
            "amountCents": 8540,
            "description": "Mercado",
            "date": 1747976400000,
            "accountId": "acc-1",
            "categoryId": "cat-spend"
        },
        {
            "transactionId": "tx-3",
            "type": "Spend",
            "amountCents": 1200,
            "description": "Café",
            "date": 1748100000000,
            "accountId": "acc-1",
            "categoryId": null
        }
    ]
}
"""
    }
}
