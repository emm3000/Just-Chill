package com.emm.justchill.core.database.account

import com.emm.justchill.core.database.shared.UndoableLedger
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.lunch
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.lunchId
import com.emm.justchill.core.database.shared.UndoableLedger.Companion.yape
import com.emm.justchill.core.domain.account.DeleteAccountUseCase
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DeleteAccountWithMovementsTest {

    private val ledger: UndoableLedger = UndoableLedger()
    private val deleteAccount: DeleteAccountUseCase = DeleteAccountUseCase(ledger.accounts, ledger.transactions)

    @Before
    fun saveAMovementOfOneOfTwoAccounts(): Unit = runBlocking {
        ledger.saveTheParents()
        ledger.transactions.create(lunchId, lunch)
    }

    @After
    fun closeTheLedger() {
        ledger.close()
    }

    @Test
    fun `an account with a live movement is refused although another account is left`() = runTest {
        val refusal: DomainException.ValidationError =
            assertFailsWith<DomainException.ValidationError> { deleteAccount(yape.accountId) }

        assertEquals(ValidationCode.AccountHasTransactions, refusal.code)
        assertEquals(listOf("cash", "yape"), liveAccounts())
    }

    @Test
    fun `an account whose movements were all deleted can go`() = runTest {
        ledger.transactionUndo.deleteWithUndo(lunchId)

        deleteAccount(yape.accountId)

        assertEquals(listOf("cash"), liveAccounts())
    }

    private fun liveAccounts(): List<String> = ledger.liveIds("accounts", "accountId")
}
