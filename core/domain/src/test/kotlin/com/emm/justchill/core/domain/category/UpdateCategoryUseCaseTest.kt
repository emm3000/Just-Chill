package com.emm.justchill.core.domain.category

import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.error.DomainException
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertFailsWith

class UpdateCategoryUseCaseTest {

    private val food = Category(CategoryId("cat-1"), "Food", "icon", "blue", CategoryType.Spend)
    private val repository = mockk<CategoryRepository> { every { all() } returns flowOf(listOf(food)) }
    private val useCase = UpdateCategoryUseCase(repository)

    private val anyUpdate = CategoryUpdate(name = "Food", icon = "icon", color = "blue")

    @Test
    fun `update should call repository with given id and update`() = runTest {
        coEvery { repository.update(any(), any()) } just Runs

        useCase(CategoryId("cat-1"), anyUpdate)

        coVerify(exactly = 1) { repository.update(CategoryId("cat-1"), anyUpdate) }
    }

    @Test
    fun `update should propagate DomainException from repository`() = runTest {
        coEvery { repository.update(any(), any()) } throws DomainException.NotFound("category")

        assertFailsWith<DomainException.NotFound> { useCase(CategoryId("cat-1"), anyUpdate) }
    }

    @Test
    fun `update should throw ValidationError when name is empty`() = runTest {
        assertFailsWith<DomainException.ValidationError> {
            useCase(CategoryId("cat-1"), anyUpdate.copy(name = ""))
        }
        coVerify(exactly = 0) { repository.update(any(), any()) }
    }

    @Test
    fun `update should throw ValidationError when name is blank`() = runTest {
        assertFailsWith<DomainException.ValidationError> {
            useCase(CategoryId("cat-1"), anyUpdate.copy(name = "   "))
        }
        coVerify(exactly = 0) { repository.update(any(), any()) }
    }
}
