package com.emm.justchill.core.domain.account

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AccountUpdaterTest {

    private val repository = mockk<AccountRepository>()
    private val accountUpdater = UpdateAccountUseCase(repository)
    private val yape: Account = Account(AccountId("yape"), "Yape", AccountType.Wallet)
    private val plin: Account = Account(AccountId("plin"), "Plin", AccountType.Wallet)

    @Test
    fun `update should call repository update with correct accountId and accountUpsert`() = runTest {
        updateNextTo(emptyList())

        val account = AccountUpsert(
            accountId = AccountId("123"),
            name = "Test Account",
        )
        accountUpdater(AccountId("123"), account)

        coVerify(exactly = 1) { repository.update(AccountId("123"), account) }
    }

    @Test
    fun `update should throw ValidationError when name is empty`() = runTest {
        val account = AccountUpsert(accountId = AccountId("123"), name = "")
        assertFailsWith<DomainException.ValidationError> {
            accountUpdater(AccountId("123"), account)
        }
        coVerify(exactly = 0) { repository.update(any(), any()) }
    }

    @Test
    fun `update should throw ValidationError when name is blank`() = runTest {
        val account = AccountUpsert(accountId = AccountId("123"), name = "   ")
        assertFailsWith<DomainException.ValidationError> {
            accountUpdater(AccountId("123"), account)
        }
        coVerify(exactly = 0) { repository.update(any(), any()) }
    }

    @Test
    fun `a rename is stored without the spaces around it`() = runTest {
        updateNextTo(listOf(yape))

        accountUpdater(yape.accountId, yape.renamed(" Yape personal "))

        coVerify { repository.update(yape.accountId, yape.renamed("Yape personal")) }
    }

    @Test
    fun `a rename to the name of another account is refused`() = runTest {
        updateNextTo(listOf(yape, plin))

        val refusal: DomainException.ValidationError =
            assertFailsWith { accountUpdater(yape.accountId, yape.renamed("PLIN")) }

        assertEquals(ValidationCode.AccountNameTaken, refusal.code)
        coVerify(exactly = 0) { repository.update(any(), any()) }
    }

    @Test
    fun `an account can change the capitals of its own name`() = runTest {
        updateNextTo(listOf(yape, plin))

        accountUpdater(yape.accountId, yape.renamed("YAPE"))

        coVerify { repository.update(yape.accountId, yape.renamed("YAPE")) }
    }

    @Test
    fun `an account that already shared its name can change its type`() = runTest {
        val sameName: Account = plin.copy(name = "Yape")
        updateNextTo(listOf(yape, sameName))
        val asCard: AccountUpsert = AccountUpsert(yape.accountId, "Yape", AccountType.CreditCard)

        accountUpdater(yape.accountId, asCard)

        coVerify { repository.update(yape.accountId, asCard) }
    }

    private fun updateNextTo(accounts: List<Account>) {
        every { repository.all() } returns flowOf(accounts)
        coEvery { repository.update(any(), any()) } just Runs
    }

    private fun Account.renamed(name: String): AccountUpsert = AccountUpsert(accountId, name, type)
}
