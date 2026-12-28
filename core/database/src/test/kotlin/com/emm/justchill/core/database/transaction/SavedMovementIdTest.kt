package com.emm.justchill.core.database.transaction

import com.emm.justchill.core.database.shared.StoredLedger
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.CreateTransactionUseCase
import com.emm.justchill.core.domain.transaction.DeleteTransactionUseCase
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.time.Clock
import kotlin.time.Instant

private const val START: String = "2026-12-01"
private const val END: String = "2027-01-01"

@RunWith(RobolectricTestRunner::class)
class SavedMovementIdTest {

    private val ledger: StoredLedger = StoredLedger()

    private val noonOfThe27th: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-27T12:00:00Z")
    }

    private val createTransaction: CreateTransactionUseCase =
        CreateTransactionUseCase(ledger.transactions, noonOfThe27th, TimeZone.UTC)
    private val deleteTransaction: DeleteTransactionUseCase = DeleteTransactionUseCase(ledger.transactions)

    private val cash: AccountUpsert = AccountUpsert(AccountId("cash"), "Efectivo")
    private val coffees: CategoryUpsert =
        CategoryUpsert(CategoryId("coffees"), "Cafés", "coffee", "brown", CategoryType.Spend)
    private val coffee: TransactionInsert = TransactionInsert(
        type = TransactionType.Spend,
        amount = Money(900L),
        description = "Café",
        categoryId = coffees.categoryId,
        occurredAt = LocalDateTime(2026, Month.DECEMBER, 27, 11, 0),
        accountId = cash.accountId,
    )

    @Before
    fun saveTheLedger(): Unit = runBlocking {
        ledger.save()
        ledger.accounts.create(cash)
        ledger.categories.create(coffees)
    }

    @After
    fun closeTheLedger() {
        ledger.close()
    }

    @Test
    fun `saving again under the same id leaves one movement`() = runTest {
        createTransaction(TransactionId("coffee"), coffee)

        createTransaction(TransactionId("coffee"), coffee)

        val stored: List<Transaction> = ledger.transactions.allInRange(START, END).first()
        assertEquals(1, stored.count { it.transactionId == TransactionId("coffee") })
    }

    @Test
    fun `deleting the id a movement was saved under leaves every read of the ledger as it was`() = runTest {
        val before: Map<String, Any?> = readTheLedger()

        createTransaction(TransactionId("coffee"), coffee)
        val saved: Map<String, Any?> = readTheLedger()
        deleteTransaction(TransactionId("coffee"))

        before.forEach { (read: String, value: Any?) -> assertNotEquals(value, saved[read], read) }
        assertEquals(before, readTheLedger())
    }

    private suspend fun readTheLedger(): Map<String, Any?> = mapOf(
        "movements" to ledger.transactions.allInRange(START, END).first(),
        "totals" to ledger.transactions.observeTotals().first(),
        "category counts" to ledger.transactions.observeCategoryUsageCounts().first(),
        "month by category" to ledger.transactions.fetchAllWithCategoryInRange(START, END).first(),
        "category ranking" to ledger.stats.topUsedCategoryIds(TransactionType.Spend, START, 5),
        "combo ranking" to ledger.stats.topUsedCombos(TransactionType.Spend, START, 5),
        "last-used account" to ledger.stats.lastUsedAccountId(),
    )
}
