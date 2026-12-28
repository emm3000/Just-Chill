package com.emm.justchill.core.database.backup

import app.cash.sqldelight.db.SqlDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.database.account.asEntity
import com.emm.justchill.core.database.account.asExternalModel
import com.emm.justchill.core.database.category.asEntity
import com.emm.justchill.core.database.category.asExternalModel
import com.emm.justchill.core.database.provideSqlDriver
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

@RunWith(RobolectricTestRunner::class)
class RestoreOverTheSeedTest {

    private val driver: SqlDriver = provideSqlDriver(RuntimeEnvironment.getApplication())
    private val database: JustChillDatabase = JustChillDatabase(driver)
    private val store: SqlDelightSnapshotStore = SqlDelightSnapshotStore(
        LedgerDatabase(database, Dispatchers.Unconfined),
        Clock.System,
    )

    private val bankAccount: Account = Account(AccountId("bcp"), "BCP", AccountType.Bank)
    private val categoriesOfTheOldSeed: List<Category> = listOf(
        spendCategory("9d2a0c6e-9d3b-4a2e-9d71-1a3e8d5a6b02", "Restaurantes", "food"),
        spendCategory("c3c1d0a2-8f12-4b9e-9a36-1c4d2f0b2f01", "Supermercado", "groceries"),
        spendCategory("b2c3d4e5-6a7b-4c9d-a1b2-c3d4e5f607", "Taxi", "taxi"),
    )

    @After
    fun closeTheLedger() {
        driver.close()
    }

    @Test
    fun `a file from before the new names leaves only the categories it carries`() = runTest {
        store.replaceAllWith(snapshot(listOf(bankAccount), categoriesOfTheOldSeed))

        assertEquals(categoriesOfTheOldSeed.toSet(), liveCategories().toSet())
        assertEquals(categoriesOfTheOldSeed.size, liveCategories().size)
    }

    @Test
    fun `a file leaves only the accounts it carries`() = runTest {
        store.replaceAllWith(snapshot(listOf(bankAccount), categoriesOfTheOldSeed))

        assertEquals(listOf(bankAccount), liveAccounts())
    }

    @Test
    fun `the ledger of a new install restores over another one with no doubles`() = runTest {
        val seeded: LocalSnapshot = store.export()

        store.replaceAllWith(seeded)

        assertEquals(seeded, store.export())
    }

    private fun liveCategories(): List<Category> =
        database.categoriesQueries.all().executeAsList().asEntity().asExternalModel()

    private fun liveAccounts(): List<Account> =
        database.accountsQueries.all().executeAsList().asEntity().asExternalModel()

    private fun spendCategory(id: String, name: String, icon: String): Category =
        Category(CategoryId(id), name, icon, "orange", CategoryType.Spend)

    private fun snapshot(accounts: List<Account>, categories: List<Category>): LocalSnapshot = LocalSnapshot(
        accounts = accounts,
        categories = categories,
        transactions = emptyList(),
        recurringMovements = null,
        loanDirections = emptySet(),
        loans = emptyList(),
        loanPayments = emptyList(),
        monthlyLimits = null,
    )
}
