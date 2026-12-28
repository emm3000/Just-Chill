package com.emm.justchill.core.database.shared

import com.emm.justchill.core.domain.transaction.Transaction
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class UpdateWithTheSameValuesTest {

    private val ledger: StoredLedger = StoredLedger()

    @Before
    fun saveTheLedger(): Unit = runBlocking { ledger.save() }

    @After
    fun closeTheLedger() {
        ledger.close()
    }

    @Test
    fun `a movement saved unchanged is a success`() = runTest {
        val before: Transaction? = ledger.transactions.find(ledger.lunchId)

        ledger.transactions.update(ledger.lunchId, ledger.lunch)

        assertEquals(before, ledger.transactions.find(ledger.lunchId))
    }

    @Test
    fun `an account saved unchanged is a success`() = runTest {
        ledger.accounts.update(ledger.account.accountId, ledger.account)

        assertEquals(ledger.account.name, ledger.accounts.find(ledger.account.accountId)?.name)
    }

    @Test
    fun `a category saved unchanged is a success`() = runTest {
        ledger.categories.update(ledger.category.categoryId, ledger.categoryUpdate)

        assertEquals(ledger.category.name, ledger.categories.all().first().single().name)
    }

    @Test
    fun `a loan saved unchanged is a success`() = runTest {
        ledger.loans.update(ledger.loan)

        assertEquals(ledger.loan, ledger.loans.byId(ledger.loan.id).first())
    }

    @Test
    fun `a payment saved unchanged is a success`() = runTest {
        ledger.payments.update(ledger.payment)

        assertEquals(ledger.payment, ledger.payments.byId(ledger.payment.id).first())
    }
}
