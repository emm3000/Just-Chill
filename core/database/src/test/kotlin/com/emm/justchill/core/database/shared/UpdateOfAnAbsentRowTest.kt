package com.emm.justchill.core.database.shared

import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertFailsWith

@RunWith(RobolectricTestRunner::class)
class UpdateOfAnAbsentRowTest {

    private val ledger: StoredLedger = StoredLedger()

    @After
    fun closeTheLedger() {
        ledger.close()
    }

    @Test
    fun `editing a movement that is not stored fails`() = runTest {
        assertFailsWith<DomainException.NotFound> { ledger.transactions.update(ledger.lunchId, ledger.lunch) }
    }

    @Test
    fun `editing a deleted movement fails`() = runTest {
        ledger.save()
        ledger.transactionUndo.deleteWithUndo(ledger.lunchId)

        assertFailsWith<DomainException.NotFound> { ledger.transactions.update(ledger.lunchId, ledger.lunch) }
    }

    @Test
    fun `editing an account that is not stored fails`() = runTest {
        assertFailsWith<DomainException.NotFound> {
            ledger.accounts.update(ledger.account.accountId, ledger.account)
        }
    }

    @Test
    fun `editing a deleted account fails`() = runTest {
        ledger.save()
        ledger.accounts.create(AccountUpsert(AccountId("cash"), "Efectivo"))
        ledger.accounts.delete(ledger.account.accountId)

        assertFailsWith<DomainException.NotFound> {
            ledger.accounts.update(ledger.account.accountId, ledger.account)
        }
    }

    @Test
    fun `editing a category that is not stored fails`() = runTest {
        assertFailsWith<DomainException.NotFound> {
            ledger.categories.update(ledger.category.categoryId, ledger.categoryUpdate)
        }
    }

    @Test
    fun `editing a deleted category fails`() = runTest {
        ledger.save()
        ledger.categories.delete(ledger.category.categoryId)

        assertFailsWith<DomainException.NotFound> {
            ledger.categories.update(ledger.category.categoryId, ledger.categoryUpdate)
        }
    }

    @Test
    fun `editing a loan that is not stored fails`() = runTest {
        assertFailsWith<DomainException.NotFound> { ledger.loans.update(ledger.loan) }
    }

    @Test
    fun `editing a deleted loan fails`() = runTest {
        ledger.save()
        ledger.loans.delete(ledger.loan.id)

        assertFailsWith<DomainException.NotFound> { ledger.loans.update(ledger.loan) }
    }

    @Test
    fun `editing a payment that is not stored fails`() = runTest {
        assertFailsWith<DomainException.NotFound> { ledger.payments.update(ledger.payment) }
    }

    @Test
    fun `editing a deleted payment fails`() = runTest {
        ledger.save()
        ledger.payments.delete(ledger.payment.id)

        assertFailsWith<DomainException.NotFound> { ledger.payments.update(ledger.payment) }
    }
}
