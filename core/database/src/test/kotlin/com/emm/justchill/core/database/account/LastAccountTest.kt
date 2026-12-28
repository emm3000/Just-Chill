package com.emm.justchill.core.database.account

import com.emm.justchill.core.database.shared.UndoableLedger
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.cash
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.yape
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class LastAccountTest {

    private val ledger: UndoableLedger = UndoableLedger()

    @Before
    fun saveTwoAccounts(): Unit = runBlocking {
        ledger.saveTheParents()
    }

    @After
    fun closeTheLedger() {
        ledger.close()
    }

    @Test
    fun `one of two accounts can be deleted`() = runTest {
        ledger.accounts.delete(yape.accountId)

        assertEquals(listOf("cash"), liveAccounts())
    }

    @Test
    fun `the write refuses the last account although a deleted one is stored`() = runTest {
        ledger.accounts.delete(yape.accountId)

        val refusal: DomainException.ValidationError =
            assertFailsWith<DomainException.ValidationError> { ledger.accounts.delete(cash.accountId) }

        assertEquals(ValidationCode.LastAccount, refusal.code)
        assertEquals(listOf("cash"), liveAccounts())
    }

    @Test
    fun `deleting an account writes inside a transaction`() = runTest {
        ledger.assertWritesInOneTransaction { ledger.accounts.delete(yape.accountId) }
    }

    private fun liveAccounts(): List<String> = ledger.liveIds("accounts", "accountId")
}
