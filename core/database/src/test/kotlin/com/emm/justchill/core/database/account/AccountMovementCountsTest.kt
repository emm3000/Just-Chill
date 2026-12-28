package com.emm.justchill.core.database.account

import com.emm.justchill.core.database.shared.UndoableLedger
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.cash
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.lunch
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.lunchId
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.yape
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.TransactionId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals

class AccountMovementCountsTest {

    private val ledger: UndoableLedger = UndoableLedger()

    @Before
    fun saveMovementsOfTwoAccounts(): Unit = runBlocking {
        ledger.saveTheParents()
        ledger.transactions.create(lunchId, lunch)
        ledger.transactions.create(TransactionId("dinner"), lunch)
        ledger.transactions.create(TransactionId("taxi"), lunch.copy(accountId = cash.accountId))
    }

    @After
    fun closeTheLedger() {
        ledger.close()
    }

    @Test
    fun `each account counts its own movements`() = runTest {
        assertEquals(mapOf(yape.accountId to 2, cash.accountId to 1), counts())
    }

    @Test
    fun `a deleted movement is not counted`() = runTest {
        ledger.transactionUndo.deleteWithUndo(lunchId)

        assertEquals(1, counts()[yape.accountId])
    }

    @Test
    fun `the counts are the ones that decide whether an account can be deleted`() = runTest {
        ledger.execute("UPDATE transactions SET type = 'Transfer', categoryId = NULL WHERE transactionId = 'lunch'")

        assertEquals(ledger.transactions.countLiveByAccount(yape.accountId).toInt(), counts()[yape.accountId])
    }

    private suspend fun counts(): Map<AccountId, Int> = ledger.accountCounts.movementCounts().first()
}
