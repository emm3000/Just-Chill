package com.emm.justchill.core.domain.account

import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.transaction.TransactionRepository
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AccountDeleterTest {

    private val repository: AccountRepository = mockk()
    private val transactionRepository: TransactionRepository = mockk()
    private val accountDeleter: DeleteAccountUseCase = DeleteAccountUseCase(repository, transactionRepository)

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
            DomainException.DatabaseReadError(RuntimeException("disk I/O error"))

        assertFailsWith<DomainException.DatabaseError> { accountDeleter(AccountId("1234")) }
    }
}
