package com.emm.justchill.core.database.account

import com.emm.justchill.core.database.Accounts
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.shared.AccountId
import org.junit.Test
import kotlin.test.assertEquals

class AccountMapperTest {

    @Test
    fun `an account whose type this build cannot read is shown as Bank, never dropped from under its movements`() {
        val stored = Accounts(
            accountId = "account-1",
            name = "Bitcoin",
            type = "Crypto",
            currency = "PEN",
            updatedAt = 2_000L,
            createdAt = 1_000L,
            userId = null,
            deletedAt = null,
            syncState = "Pending",
        )

        assertEquals(
            listOf(Account(accountId = AccountId("account-1"), name = "Bitcoin", type = AccountType.Bank)),
            listOf(stored).asExternalModel(),
        )
    }
}
