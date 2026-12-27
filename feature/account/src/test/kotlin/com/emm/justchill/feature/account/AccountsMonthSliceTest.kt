package com.emm.justchill.feature.account

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AccountsMonthSliceTest {

    private val bank: Account = Account(accountId = AccountId("acc-1"), name = "BCP")
    private val cash: Account = Account(accountId = AccountId("acc-2"), name = "Efectivo")
    private val september: YearMonth = YearMonth(2026, Month.SEPTEMBER)

    @Test
    fun `a row of the month just left never counts in the new one`() {
        val augustRow: Transaction = movement(TransactionType.Spend, cents = 5_000L, account = bank)
            .copy(occurredAt = LocalDateTime(2026, Month.AUGUST, 31, 23, 50))

        val slice: AccountsMonthSlice = accountsMonthSlice(listOf(bank), listOf(augustRow), september)

        assertEquals(0, slice.accounts.single().movementCount)
    }

    @Test
    fun `the month's net is what came in minus what went out, across every account`() {
        val slice: AccountsMonthSlice = sliceOf(
            movement(TransactionType.Income, cents = 320_000L, account = bank),
            movement(TransactionType.Spend, cents = 128_450L, account = cash),
        )

        assertEquals("+S/\u00A01,915.50", slice.net)
        assertTrue(slice.netIsPositive)
    }

    @Test
    fun `a month that spent more than it earned nets negative`() {
        val slice: AccountsMonthSlice = sliceOf(
            movement(TransactionType.Income, cents = 10_000L, account = bank),
            movement(TransactionType.Spend, cents = 12_600L, account = cash),
        )

        assertEquals("−S/\u00A026.00", slice.net)
        assertFalse(slice.netIsPositive)
    }

    private fun sliceOf(vararg movements: Transaction): AccountsMonthSlice =
        accountsMonthSlice(listOf(bank, cash), movements.toList(), september)

    private fun movement(type: TransactionType, cents: Long, account: Account): Transaction = Transaction(
        transactionId = TransactionId("tx-$cents"),
        type = type,
        amount = Money(cents),
        description = "",
        occurredAt = LocalDateTime(2026, Month.SEPTEMBER, 10, 12, 0),
        accountId = account.accountId,
        categoryId = null,
    )
}
