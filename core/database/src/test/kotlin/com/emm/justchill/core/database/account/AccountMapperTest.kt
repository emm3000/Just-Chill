package com.emm.justchill.core.database.account

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.shared.AccountId
import org.junit.Test
import kotlin.test.assertEquals

class AccountMapperTest {

    @Test
    fun `an account whose type this build cannot read is shown as Bank, never dropped from under its movements`() {
        val stored = AccountEntity(
            accountId = "account-1",
            name = "Bitcoin",
            type = "Crypto",
            updatedAt = 2_000L,
            createdAt = 1_000L,
        )

        assertEquals(
            listOf(Account(accountId = AccountId("account-1"), name = "Bitcoin", type = AccountType.Bank)),
            listOf(stored).asExternalModel(),
        )
    }
}
