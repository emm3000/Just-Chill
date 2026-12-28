package com.emm.justchill.feature.category.addcategory

import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.category.CreateCategoryUseCase
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.feature.category.FakeCategoryRepository
import com.emm.justchill.feature.category.food
import com.emm.justchill.feature.category.form.CategoryFormChange
import com.emm.justchill.feature.category.form.CategoryWriteFailure
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AddCategoryViewModelTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule()

    private val repository = FakeCategoryRepository(food)
    private val ids: UniqueIdProvider = object : UniqueIdProvider {
        override val id: String = "new"
    }

    @Test
    fun `it saves the name, the icon and the colour under the type it was opened for`() = runTest {
        val viewModel: AddCategoryViewModel = openForm(CategoryType.Income)
        viewModel.change(CategoryFormChange.NameTyped(" Alquiler "))
        viewModel.change(CategoryFormChange.IconPicked("pets"))
        viewModel.change(CategoryFormChange.ColorPicked("teal"))

        viewModel.onIntent(AddCategoryIntent.SaveClicked)

        assertEquals(
            listOf(CategoryUpsert(CategoryId("new"), "Alquiler", "pets", "teal", CategoryType.Income)),
            repository.created,
        )
    }

    @Test
    fun `a double tap on save creates one category`() = runTest {
        val viewModel: AddCategoryViewModel = openForm()
        val effects: List<AddCategoryEffect> = effectsOf(viewModel)
        viewModel.change(CategoryFormChange.NameTyped("Mascotas"))

        viewModel.onIntent(AddCategoryIntent.SaveClicked)
        viewModel.onIntent(AddCategoryIntent.SaveClicked)

        assertEquals(1, repository.created.size)
        assertIs<AddCategoryEffect.CategorySaved>(effects.single())
    }

    @Test
    fun `a repeated name fails under the name`() = runTest {
        val viewModel: AddCategoryViewModel = openForm()
        viewModel.change(CategoryFormChange.NameTyped("comida"))

        viewModel.onIntent(AddCategoryIntent.SaveClicked)

        assertEquals(CategoryWriteFailure.NameRepeated, viewModel.state.value.form.saving.failure)
    }

    @Test
    fun `a write that fails can be tried again`() = runTest {
        repository.isWritable = false
        val viewModel: AddCategoryViewModel = openForm()
        val effects: List<AddCategoryEffect> = effectsOf(viewModel)
        viewModel.change(CategoryFormChange.NameTyped("Mascotas"))
        viewModel.onIntent(AddCategoryIntent.SaveClicked)
        assertEquals(CategoryWriteFailure.NotWritten, viewModel.state.value.form.saving.failure)

        repository.isWritable = true
        viewModel.onIntent(AddCategoryIntent.SaveClicked)

        assertIs<AddCategoryEffect.CategorySaved>(effects.single())
    }

    @Test
    fun `an untouched form leaves without a question`() = runTest {
        val viewModel: AddCategoryViewModel = openForm()
        val effects: List<AddCategoryEffect> = effectsOf(viewModel)

        viewModel.onIntent(AddCategoryIntent.BackClicked)

        assertEquals(listOf<AddCategoryEffect>(AddCategoryEffect.NavigateBack), effects)
        assertFalse(viewModel.state.value.isLeaveAsked)
    }

    @Test
    fun `a changed form asks before it leaves`() = runTest {
        val viewModel: AddCategoryViewModel = openForm()
        val effects: List<AddCategoryEffect> = effectsOf(viewModel)
        viewModel.change(CategoryFormChange.ColorPicked("red"))

        viewModel.onIntent(AddCategoryIntent.BackClicked)
        assertTrue(viewModel.state.value.isLeaveAsked)
        assertEquals(emptyList(), effects)

        viewModel.onIntent(AddCategoryIntent.LeaveConfirmed)
        assertEquals(listOf<AddCategoryEffect>(AddCategoryEffect.NavigateBack), effects)
    }

    @Test
    fun `staying keeps what was picked`() = runTest {
        val viewModel: AddCategoryViewModel = openForm()
        viewModel.change(CategoryFormChange.ColorPicked("red"))
        viewModel.onIntent(AddCategoryIntent.BackClicked)

        viewModel.onIntent(AddCategoryIntent.LeaveDismissed)

        assertFalse(viewModel.state.value.isLeaveAsked)
        assertEquals("red", viewModel.state.value.form.colorId)
    }

    @Test
    fun `it cannot be left while it saves`() = runTest {
        repository.writeGate = CompletableDeferred()
        val viewModel: AddCategoryViewModel = openForm()
        val effects: List<AddCategoryEffect> = effectsOf(viewModel)
        viewModel.change(CategoryFormChange.NameTyped("Mascotas"))
        viewModel.onIntent(AddCategoryIntent.SaveClicked)

        viewModel.onIntent(AddCategoryIntent.BackClicked)

        assertFalse(viewModel.state.value.isLeaveAsked)
        assertEquals(emptyList(), effects)
    }

    private fun openForm(type: CategoryType = CategoryType.Spend): AddCategoryViewModel =
        AddCategoryViewModel(CreateCategoryUseCase(repository, ids), initialType = type, initialName = "")

    private fun AddCategoryViewModel.change(change: CategoryFormChange) {
        onIntent(AddCategoryIntent.FormChanged(change))
    }

    private fun TestScope.effectsOf(viewModel: AddCategoryViewModel): List<AddCategoryEffect> {
        val effects: MutableList<AddCategoryEffect> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.effect.toList(effects) }
        return effects
    }
}
