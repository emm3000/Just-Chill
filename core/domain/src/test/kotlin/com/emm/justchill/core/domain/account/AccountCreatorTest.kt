package com.emm.justchill.core.domain.account

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AccountCreatorTest {

    private val repository = mockk<AccountRepository>()
    private val uniqueIdProvider = mockk<UniqueIdProvider>()
    private val accountCreator = CreateAccountUseCase(repository, uniqueIdProvider)

    @Test
    fun `create should call repository create with correct accountUpsert`() = runTest {
        every { uniqueIdProvider.id } returns "test-id"
        every { repository.all() } returns flowOf(emptyList())
        coEvery { repository.create(any()) } just Runs

        accountCreator(name = "Test Account")

        verify(exactly = 1) { repository.all() }
        coVerify(exactly = 1) { repository.create(any()) }

        confirmVerified(repository)
    }

    @Test
    fun `create should throw ValidationError when name is empty`() = runTest {
        assertFailsWith<DomainException.ValidationError> {
            accountCreator(name = "")
        }
        coVerify(exactly = 0) { repository.create(any()) }
    }

    @Test
    fun `create should throw ValidationError when name is blank`() = runTest {
        assertFailsWith<DomainException.ValidationError> {
            accountCreator(name = "   ")
        }
        coVerify(exactly = 0) { repository.create(any()) }
    }

    @Test
    fun `a name is stored without the spaces around it`() = runTest {
        saveNextTo(emptyList())

        accountCreator(name = "  Caja Arequipa ", type = AccountType.Bank)

        coVerify { repository.create(AccountUpsert(AccountId("test-id"), "Caja Arequipa", AccountType.Bank)) }
    }

    @Test
    fun `the id that is returned is the one stored`() = runTest {
        saveNextTo(emptyList())

        assertEquals(AccountId("test-id"), accountCreator(name = "Yape"))
    }

    @Test
    fun `a name that another account has is refused whatever its capitals or the spaces around it`() = runTest {
        saveNextTo(listOf(Account(AccountId("yape"), " Yape", AccountType.Wallet)))

        val refusal: DomainException.ValidationError = assertFailsWith { accountCreator(name = "yape  ") }

        assertEquals(ValidationCode.AccountNameTaken, refusal.code)
        coVerify(exactly = 0) { repository.create(any()) }
    }

    @Test
    fun `accounts that cannot be read are a failed write`() = runTest {
        every { repository.all() } returns flow {
            throw DomainException.DatabaseReadError(
                IllegalStateException(),
                isDefect = true,
            )
        }

        assertFailsWith<DomainException.DatabaseError> { accountCreator(name = "Yape") }
    }

    private fun saveNextTo(accounts: List<Account>) {
        every { uniqueIdProvider.id } returns "test-id"
        every { repository.all() } returns flowOf(accounts)
        coEvery { repository.create(any()) } just Runs
    }
}
