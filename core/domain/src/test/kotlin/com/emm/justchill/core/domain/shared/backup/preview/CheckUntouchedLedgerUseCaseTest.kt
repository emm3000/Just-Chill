package com.emm.justchill.core.domain.shared.backup.preview

import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Month
import org.junit.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CheckUntouchedLedgerUseCaseTest {

    @Test
    fun `a new install is untouched`() = runTest {
        assertTrue(isUntouched(newInstall))
    }

    @Test
    fun `an install of the old seed is untouched`() = runTest {
        assertTrue(isUntouched(emptyLedger.copy(categories = listOf(oldSeededFood))))
    }

    @Test
    fun `the order of the rows does not matter`() = runTest {
        assertTrue(isUntouched(newInstall.copy(categories = newInstall.categories.reversed())))
    }

    @Test
    fun `a limit alone touches the ledger`() = runTest {
        assertFalse(isUntouched(newInstall.copy(monthlyLimits = listOf(limitFrom(Month.DECEMBER)))))
    }

    @Test
    fun `a limit removed in the month that set it leaves the ledger untouched`() = runTest {
        assertTrue(isUntouched(newInstall.copy(monthlyLimits = listOf(limitFrom(Month.DECEMBER, amount = null)))))
    }

    @Test
    fun `a limit that a closed month keeps touches the ledger`() = runTest {
        val limits: List<MonthlyLimit> = listOf(limitFrom(Month.NOVEMBER), limitFrom(Month.DECEMBER, amount = null))

        assertFalse(isUntouched(newInstall.copy(monthlyLimits = limits)))
    }

    @Test
    fun `an account made by hand alone touches the ledger`() = runTest {
        assertFalse(isUntouched(newInstall.copy(accounts = listOf(seededAccount, accountMadeByHand))))
    }

    @Test
    fun `a category made by hand alone touches the ledger`() = runTest {
        assertFalse(isUntouched(newInstall.copy(categories = newInstall.categories + categoryMadeByHand)))
    }

    @Test
    fun `a movement alone touches the ledger`() = runTest {
        assertFalse(isUntouched(newInstall.copy(transactions = listOf(movement("lunch")))))
    }

    @Test
    fun `a debt alone touches the ledger`() = runTest {
        assertFalse(isUntouched(newInstall.copy(loans = listOf(debt("ana")))))
    }

    @Test
    fun `a renamed seeded category touches the ledger`() = runTest {
        val renamed: LocalSnapshot = newInstall.copy(categories = listOf(seededFood.copy(name = "Menú"), seededSalary))

        assertFalse(isUntouched(renamed))
    }

    @Test
    fun `a renamed seeded account touches the ledger`() = runTest {
        assertFalse(isUntouched(newInstall.copy(accounts = listOf(seededAccount.copy(name = "Billetera")))))
    }

    @Test
    fun `a deleted seeded category touches the ledger`() = runTest {
        assertFalse(isUntouched(newInstall.copy(categories = listOf(seededFood))))
    }

    @Test
    fun `a deleted seeded account touches the ledger`() = runTest {
        assertFalse(isUntouched(newInstall.copy(accounts = emptyList())))
    }

    @Test
    fun `rows of two different seeds touch the ledger`() = runTest {
        assertFalse(isUntouched(newInstall.copy(categories = listOf(oldSeededFood, seededSalary))))
    }

    private suspend fun isUntouched(ledger: LocalSnapshot): Boolean =
        CheckUntouchedLedgerUseCase(liveLedger = { ledger }, seeds = twoSeeds)()
}
