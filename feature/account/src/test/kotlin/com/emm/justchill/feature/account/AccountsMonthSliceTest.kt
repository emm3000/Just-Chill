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

class AccountsMonthSliceTest {

    @Test
    fun `a row of the month just left never counts in the new one`() {
        val account = Account(accountId = AccountId("acc-1"), name = "BCP")
        val augustRow = Transaction(
            transactionId = TransactionId("tx-1"),
            type = TransactionType.Spend,
            amount = Money(5_000L),
            description = "",
            occurredAt = LocalDateTime(2026, Month.AUGUST, 31, 23, 50),
            accountId = account.accountId,
            categoryId = null,
        )

        val slice: AccountsMonthSlice =
            accountsMonthSlice(listOf(account), listOf(augustRow), YearMonth(2026, Month.SEPTEMBER))

        assertEquals(0, slice.accounts.single().movementCount)
    }
}
