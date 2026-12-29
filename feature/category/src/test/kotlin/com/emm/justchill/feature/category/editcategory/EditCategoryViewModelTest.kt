package com.emm.justchill.feature.category.editcategory

import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.domain.category.DeleteCategoryUseCase
import com.emm.justchill.core.domain.category.MovementCounts
import com.emm.justchill.core.domain.category.UpdateCategoryUseCase
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.feature.category.FakeCategoryRepository
import com.emm.justchill.feature.category.FakeMovementCountsRepository
import com.emm.justchill.feature.category.food
import com.emm.justchill.feature.category.form.CategoryFormChange
import com.emm.justchill.feature.category.form.CategoryWriteFailure
import com.emm.justchill.feature.category.transport
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class EditCategoryViewModelTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val repository = FakeCategoryRepository(food, transport)
    private val counts = FakeMovementCountsRepository(byCategory = mapOf(food.categoryId to 142))

    @Test
    fun `it opens on the category with its movements`() = runTest {
        val page: EditCategoryPage.Editing = openEditor().editing()

        assertEquals("Comida", page.form.name)
        assertEquals(142, page.movementCount)
        assertFalse(page.form.hasChanges)
    }

    @Test
    fun `it saves the name, the icon and the colour`() = runTest {
        val viewModel: EditCategoryViewModel = openEditor()
        val effects: List<EditCategoryEffect> = effectsOf(viewModel)
        viewModel.change(CategoryFormChange.NameTyped("Almuerzos"))
        viewModel.change(CategoryFormChange.IconPicked("pets"))
        viewModel.change(CategoryFormChange.ColorPicked("teal"))

        viewModel.onIntent(EditCategoryIntent.SaveClicked(viewModel.editing().form.name))
        advanceUntilIdle()

        assertEquals(listOf(CategoryUpdate("Almuerzos", "pets", "teal")), repository.updates)
        assertEquals(listOf<EditCategoryEffect>(EditCategoryEffect.CategorySaved), effects)
    }

    @Test
    fun `a double tap on save writes once`() = runTest {
        val viewModel: EditCategoryViewModel = openEditor()
        viewModel.change(CategoryFormChange.NameTyped("Almuerzos"))

        viewModel.onIntent(EditCategoryIntent.SaveClicked(viewModel.editing().form.name))
        viewModel.onIntent(EditCategoryIntent.SaveClicked(viewModel.editing().form.name))
        advanceUntilIdle()

        assertEquals(1, repository.updates.size)
    }

    @Test
    fun `an unchanged category is not written`() = runTest {
        val viewModel: EditCategoryViewModel = openEditor()

        viewModel.onIntent(EditCategoryIntent.SaveClicked(viewModel.editing().form.name))
        advanceUntilIdle()

        assertEquals(emptyList(), repository.updates)
    }

    @Test
    fun `a repeated name fails under the name`() = runTest {
        val viewModel: EditCategoryViewModel = openEditor()
        viewModel.change(CategoryFormChange.NameTyped("transporte"))

        viewModel.onIntent(EditCategoryIntent.SaveClicked(viewModel.editing().form.name))
        advanceUntilIdle()

        assertEquals(CategoryWriteFailure.NameRepeated, viewModel.editing().form.saving.failure)
    }

    @Test
    fun `a category that a restore removes is said to be gone`() = runTest {
        val viewModel: EditCategoryViewModel = openEditor()
        viewModel.change(CategoryFormChange.NameTyped("Almuerzos"))

        repository.ledger.value = listOf(transport)
        advanceUntilIdle()

        assertEquals(EditCategoryPage.Gone, viewModel.state.value.page)
    }

    @Test
    fun `deleting never says the category is gone`() = runTest {
        val viewModel: EditCategoryViewModel = openEditor()
        val effects: List<EditCategoryEffect> = effectsOf(viewModel)
        viewModel.onIntent(EditCategoryIntent.DeleteClicked)

        viewModel.onIntent(EditCategoryIntent.DeleteConfirmed)
        viewModel.onIntent(EditCategoryIntent.DeleteConfirmed)
        advanceUntilIdle()

        assertEquals(listOf(food.categoryId), repository.deleted)
        assertEquals(listOf(transport), repository.ledger.value)
        assertIs<EditCategoryPage.Editing>(viewModel.state.value.page)
        assertEquals(listOf<EditCategoryEffect>(EditCategoryEffect.CategoryDeleted("Comida")), effects)
    }

    @Test
    fun `a delete that fails stays on its question`() = runTest {
        repository.isWritable = false
        val viewModel: EditCategoryViewModel = openEditor()
        viewModel.onIntent(EditCategoryIntent.DeleteClicked)

        viewModel.onIntent(EditCategoryIntent.DeleteConfirmed)
        advanceUntilIdle()

        val sheet: EditCategorySheet.Delete = assertIs<EditCategorySheet.Delete>(viewModel.editing().sheet)
        assertEquals(CategoryWriteFailure.NotWritten, sheet.attempt.failure)
    }

    @Test
    fun `the question cannot be dismissed while it deletes`() = runTest {
        repository.writeGate = CompletableDeferred()
        val viewModel: EditCategoryViewModel = openEditor()
        viewModel.onIntent(EditCategoryIntent.DeleteClicked)
        viewModel.onIntent(EditCategoryIntent.DeleteConfirmed)

        viewModel.onIntent(EditCategoryIntent.SheetDismissed)

        assertIs<EditCategorySheet.Delete>(viewModel.editing().sheet)
    }

    @Test
    fun `the question counts the movements of now`() = runTest {
        val viewModel: EditCategoryViewModel = openEditor()
        viewModel.onIntent(EditCategoryIntent.DeleteClicked)

        counts.counts.value = MovementCounts(mapOf(food.categoryId to 1), uncategorizedSpends = 0)
        advanceUntilIdle()

        assertEquals(1, viewModel.editing().movementCount)
        assertIs<EditCategorySheet.Delete>(viewModel.editing().sheet)
    }

    @Test
    fun `it cannot be left while it saves`() = runTest {
        repository.writeGate = CompletableDeferred()
        val viewModel: EditCategoryViewModel = openEditor()
        val effects: List<EditCategoryEffect> = effectsOf(viewModel)
        viewModel.change(CategoryFormChange.NameTyped("Almuerzos"))
        viewModel.onIntent(EditCategoryIntent.SaveClicked(viewModel.editing().form.name))

        viewModel.onIntent(EditCategoryIntent.FormBackClicked(viewModel.editing().form.name))
        advanceUntilIdle()

        assertNull(viewModel.editing().sheet)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `a read that fails later keeps what was typed`() = runTest {
        val viewModel: EditCategoryViewModel = openEditor()
        viewModel.change(CategoryFormChange.NameTyped("Almuerzos"))

        failTheNextRead()

        assertEquals("Almuerzos", viewModel.editing().form.name)
    }

    @Test
    fun `asking to delete reads again the count a failed read left behind`() = runTest {
        val viewModel: EditCategoryViewModel = openEditor()
        failTheNextRead()
        repository.isReadable = true
        counts.counts.value = MovementCounts(mapOf(food.categoryId to 143), uncategorizedSpends = 0)

        viewModel.onIntent(EditCategoryIntent.DeleteClicked)
        advanceUntilIdle()

        assertEquals(143, viewModel.editing().movementCount)
        assertIs<EditCategorySheet.Delete>(viewModel.editing().sheet)
    }

    @Test
    fun `the question gives no count when it cannot be read again`() = runTest {
        val viewModel: EditCategoryViewModel = openEditor()
        failTheNextRead()

        viewModel.onIntent(EditCategoryIntent.DeleteClicked)
        advanceUntilIdle()

        assertNull(viewModel.editing().movementCount)
        assertIs<EditCategorySheet.Delete>(viewModel.editing().sheet)
    }

    @Test
    fun `leaving with changes asks first`() = runTest {
        val viewModel: EditCategoryViewModel = openEditor()
        val effects: List<EditCategoryEffect> = effectsOf(viewModel)
        viewModel.change(CategoryFormChange.IconPicked("pets"))

        viewModel.onIntent(EditCategoryIntent.FormBackClicked(viewModel.editing().form.name))
        advanceUntilIdle()
        assertEquals(EditCategorySheet.LeaveUnsaved, viewModel.editing().sheet)
        assertEquals(emptyList(), effects)

        viewModel.onIntent(EditCategoryIntent.LeaveConfirmed)
        advanceUntilIdle()
        assertEquals(listOf<EditCategoryEffect>(EditCategoryEffect.NavigateBack), effects)
    }

    @Test
    fun `nothing is saved once leaving is confirmed`() = runTest {
        val viewModel: EditCategoryViewModel = openEditor()
        val effects: List<EditCategoryEffect> = effectsOf(viewModel)
        viewModel.change(CategoryFormChange.NameTyped("Almuerzos"))
        viewModel.onIntent(EditCategoryIntent.FormBackClicked("Almuerzos"))
        viewModel.onIntent(EditCategoryIntent.LeaveConfirmed)

        viewModel.onIntent(EditCategoryIntent.SaveClicked("Almuerzos"))
        advanceUntilIdle()

        assertEquals(emptyList(), repository.updates)
        assertEquals(listOf<EditCategoryEffect>(EditCategoryEffect.NavigateBack), effects)
    }

    @Test
    fun `nothing is deleted once leaving is confirmed`() = runTest {
        val viewModel: EditCategoryViewModel = openEditor()
        val effects: List<EditCategoryEffect> = effectsOf(viewModel)
        viewModel.change(CategoryFormChange.NameTyped("Almuerzos"))
        viewModel.onIntent(EditCategoryIntent.FormBackClicked("Almuerzos"))
        viewModel.onIntent(EditCategoryIntent.LeaveConfirmed)

        viewModel.onIntent(EditCategoryIntent.DeleteClicked)
        viewModel.onIntent(EditCategoryIntent.DeleteConfirmed)
        advanceUntilIdle()

        assertEquals(emptyList(), repository.deleted)
        assertEquals(listOf<EditCategoryEffect>(EditCategoryEffect.NavigateBack), effects)
    }

    @Test
    fun `leaving is confirmed once`() = runTest {
        val viewModel: EditCategoryViewModel = openEditor()
        val effects: List<EditCategoryEffect> = effectsOf(viewModel)
        viewModel.change(CategoryFormChange.NameTyped("Almuerzos"))

        repeat(2) {
            viewModel.onIntent(EditCategoryIntent.FormBackClicked("Almuerzos"))
            viewModel.onIntent(EditCategoryIntent.LeaveConfirmed)
        }
        advanceUntilIdle()

        assertEquals(listOf<EditCategoryEffect>(EditCategoryEffect.NavigateBack), effects)
    }

    @Test
    fun `nothing is saved while it asks before it leaves`() = runTest {
        val viewModel: EditCategoryViewModel = openEditor()
        val effects: List<EditCategoryEffect> = effectsOf(viewModel)
        viewModel.change(CategoryFormChange.NameTyped("Almuerzos"))
        viewModel.onIntent(EditCategoryIntent.FormBackClicked("Almuerzos"))

        viewModel.onIntent(EditCategoryIntent.SaveClicked("Almuerzos"))
        viewModel.onIntent(EditCategoryIntent.LeaveConfirmed)
        advanceUntilIdle()

        assertEquals(emptyList(), repository.updates)
        assertEquals(listOf<EditCategoryEffect>(EditCategoryEffect.NavigateBack), effects)
    }

    @Test
    fun `nothing is saved while it asks before it deletes`() = runTest {
        val viewModel: EditCategoryViewModel = openEditor()
        val effects: List<EditCategoryEffect> = effectsOf(viewModel)
        viewModel.change(CategoryFormChange.NameTyped("Almuerzos"))
        viewModel.onIntent(EditCategoryIntent.DeleteClicked)

        viewModel.onIntent(EditCategoryIntent.SaveClicked("Almuerzos"))
        advanceUntilIdle()

        assertEquals(emptyList(), repository.updates)
    }

    @Test
    fun `nothing is saved once deleting is confirmed`() = runTest {
        val viewModel: EditCategoryViewModel = openEditor()
        val effects: List<EditCategoryEffect> = effectsOf(viewModel)
        viewModel.change(CategoryFormChange.NameTyped("Almuerzos"))
        viewModel.onIntent(EditCategoryIntent.DeleteClicked)
        viewModel.onIntent(EditCategoryIntent.DeleteConfirmed)

        viewModel.onIntent(EditCategoryIntent.SaveClicked("Almuerzos"))
        advanceUntilIdle()

        assertEquals(emptyList(), repository.updates)
        assertEquals(listOf<EditCategoryEffect>(EditCategoryEffect.CategoryDeleted("Comida")), effects)
    }

    @Test
    fun `a save after staying is written at once`() = runTest {
        val viewModel: EditCategoryViewModel = openEditor()
        val effects: List<EditCategoryEffect> = effectsOf(viewModel)
        viewModel.change(CategoryFormChange.NameTyped("Almuerzos"))
        viewModel.onIntent(EditCategoryIntent.FormBackClicked("Almuerzos"))
        viewModel.onIntent(EditCategoryIntent.SheetDismissed)

        viewModel.onIntent(EditCategoryIntent.SaveClicked("Almuerzos"))
        advanceUntilIdle()

        assertEquals("Almuerzos", repository.updates.single().name)
        assertEquals(listOf<EditCategoryEffect>(EditCategoryEffect.CategorySaved), effects)
    }

    @Test
    fun `staying keeps what was typed`() = runTest {
        val viewModel: EditCategoryViewModel = openEditor()
        viewModel.change(CategoryFormChange.NameTyped("Almuerzos"))
        viewModel.onIntent(EditCategoryIntent.FormBackClicked(viewModel.editing().form.name))

        viewModel.onIntent(EditCategoryIntent.SheetDismissed)

        assertNull(viewModel.editing().sheet)
        assertEquals("Almuerzos", viewModel.editing().form.name)
    }

    @Test
    fun `a retry goes from the failure to loading and to the form`() = runTest {
        repository.isReadable = false
        val viewModel: EditCategoryViewModel = openEditor()
        val pages: List<EditCategoryPage> = pagesOf(viewModel)
        repository.isReadable = true

        viewModel.onIntent(EditCategoryIntent.RetryClicked)
        advanceUntilIdle()

        assertEquals(listOf(EditCategoryPage.Unreadable, EditCategoryPage.Loading, viewModel.editing()), pages)
        assertEquals("Comida", viewModel.editing().form.name)
    }

    @Test
    fun `what is stored is the name that came with the save`() = runTest {
        val viewModel: EditCategoryViewModel = openEditor()
        viewModel.change(CategoryFormChange.NameTyped("Almuerzo"))

        viewModel.onIntent(EditCategoryIntent.SaveClicked("Almuerzos"))
        advanceUntilIdle()

        assertEquals("Almuerzos", repository.updates.single().name)
    }

    @Test
    fun `a name that only came with Back is a change`() = runTest {
        val viewModel: EditCategoryViewModel = openEditor()

        viewModel.onIntent(EditCategoryIntent.FormBackClicked("Comidas"))

        assertEquals(EditCategorySheet.LeaveUnsaved, viewModel.editing().sheet)
    }

    @Test
    fun `a name that came with Back as it began is no change`() = runTest {
        val viewModel: EditCategoryViewModel = openEditor()
        val effects: List<EditCategoryEffect> = effectsOf(viewModel)
        viewModel.change(CategoryFormChange.NameTyped("Comidas"))

        viewModel.onIntent(EditCategoryIntent.FormBackClicked("Comida"))
        advanceUntilIdle()

        assertNull(viewModel.editing().sheet)
        assertEquals(listOf<EditCategoryEffect>(EditCategoryEffect.NavigateBack), effects)
    }

    @Test
    fun `a page with no form leaves without a question`() = runTest {
        repository.isReadable = false
        val viewModel: EditCategoryViewModel = openEditor()
        val effects: List<EditCategoryEffect> = effectsOf(viewModel)

        viewModel.onIntent(EditCategoryIntent.BackClicked)
        advanceUntilIdle()

        assertEquals(listOf<EditCategoryEffect>(EditCategoryEffect.NavigateBack), effects)
    }

    private fun TestScope.openEditor(): EditCategoryViewModel {
        val viewModel = EditCategoryViewModel(
            categoryRepository = repository,
            movementCountsRepository = counts,
            updateCategory = UpdateCategoryUseCase(repository),
            deleteCategory = DeleteCategoryUseCase(repository),
            categoryId = food.categoryId.value,
        )
        advanceUntilIdle()
        return viewModel
    }

    private fun TestScope.failTheNextRead() {
        repository.isReadable = false
        repository.ledger.value = listOf(food)
        advanceUntilIdle()
    }

    private fun EditCategoryViewModel.editing(): EditCategoryPage.Editing =
        assertIs<EditCategoryPage.Editing>(state.value.page)

    private fun EditCategoryViewModel.change(change: CategoryFormChange) {
        onIntent(EditCategoryIntent.FormChanged(change))
    }

    private fun TestScope.pagesOf(viewModel: EditCategoryViewModel): List<EditCategoryPage> {
        val pages: MutableList<EditCategoryPage> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.state.map { state: EditCategoryUiState -> state.page }.toList(pages)
        }
        return pages
    }

    private fun TestScope.effectsOf(viewModel: EditCategoryViewModel): List<EditCategoryEffect> {
        val effects: MutableList<EditCategoryEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effect.toList(effects) }
        return effects
    }
}
