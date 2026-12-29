package com.emm.justchill.core.domain.account

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.transaction.TransactionRepository
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AccountDeleterTest {

    private val repository: AccountRepository = mockk()
    private val transactionRepository: TransactionRepository = mockk()
    private val otherAccount: Account = Account(AccountId("other"), "Efectivo")
    private val accountDeleter: DeleteAccountUseCase = DeleteAccountUseCase(repository, transactionRepository)

    @Before
    fun keepAnotherAccount() {
        every { repository.all() } returns flowOf(listOf(Account(AccountId("1234"), "Yape"), otherAccount))
    }

    @Test
    fun `the last account is refused before its movements are counted`() = runTest {
        every { repository.all() } returns flowOf(listOf(otherAccount))

        val refusal: DomainException.ValidationError = assertFailsWith<DomainException.ValidationError> {
            accountDeleter(otherAccount.accountId)
        }

        assertEquals(ValidationCode.LastAccount, refusal.code)
        coVerify(exactly = 0) { transactionRepository.countLiveByAccount(any()) }
    }

    @Test
    fun `an account already gone is not taken for the last one`() = runTest {
        every { repository.all() } returns flowOf(listOf(otherAccount))
        coEvery { transactionRepository.countLiveByAccount(any()) } returns 0L
        coEvery { repository.delete(any()) } just Runs

        accountDeleter(AccountId("1234"))

        coVerify(exactly = 1) { repository.delete(AccountId("1234")) }
    }

    @Test
    fun `delete should call repository delete when account has no live transactions`() = runTest {
        coEvery { transactionRepository.countLiveByAccount(any()) } returns 0L
        coEvery { repository.delete(any()) } just Runs

        accountDeleter(AccountId("1234"))

        coVerify(exactly = 1) { repository.delete(AccountId("1234")) }
    }

    @Test
    fun `delete should throw ValidationError when account has live transactions`() = runTest {
        coEvery { transactionRepository.countLiveByAccount(any()) } returns 3L

        assertFailsWith<DomainException.ValidationError> {
            accountDeleter(AccountId("1234"))
        }
        coVerify(exactly = 0) { repository.delete(any()) }
    }

    @Test
    fun `delete should succeed when account has only tombstoned transactions`() = runTest {
        coEvery { transactionRepository.countLiveByAccount(any()) } returns 0L
        coEvery { repository.delete(any()) } just Runs

        accountDeleter(AccountId("acc-tombstoned"))

        coVerify(exactly = 1) { repository.delete(AccountId("acc-tombstoned")) }
    }

    @Test
    fun `delete ValidationError message for live transactions is exact`() = runTest {
        coEvery { transactionRepository.countLiveByAccount(any()) } returns 1L

        val ex: DomainException.ValidationError = assertFailsWith<DomainException.ValidationError> {
            accountDeleter(AccountId("acc-1"))
        }
        assertEquals(
            "Cannot delete an account with transactions. Delete or move them first.",
            ex.message,
        )
    }

    @Test
    fun `an account whose movements cannot be counted is a failed write`() = runTest {
        coEvery { transactionRepository.countLiveByAccount(any()) } throws
            DomainException.DatabaseReadError(RuntimeException("disk I/O error"), isDefect = true)

        assertFailsWith<DomainException.DatabaseError> { accountDeleter(AccountId("1234")) }
    }
}
