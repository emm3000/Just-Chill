package com.emm.justchill.feature.category.editcategory

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.DeleteCategoryUseCase
import com.emm.justchill.core.domain.category.MovementCounts
import com.emm.justchill.core.domain.category.MovementCountsRepository
import com.emm.justchill.core.domain.category.UpdateCategoryUseCase
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import com.emm.justchill.feature.category.form.CategoryFormUi
import com.emm.justchill.feature.category.form.CategoryWriteFailure
import com.emm.justchill.feature.category.form.WriteAttempt
import com.emm.justchill.feature.category.form.toCategoryWriteFailure
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach

class EditCategoryViewModel(
    private val categoryRepository: CategoryRepository,
    private val movementCountsRepository: MovementCountsRepository,
    private val updateCategory: UpdateCategoryUseCase,
    private val deleteCategory: DeleteCategoryUseCase,
    categoryId: String,
) : MviViewModel<EditCategoryUiState, EditCategoryIntent, EditCategoryEffect>(EditCategoryUiState()) {

    private val editedId: CategoryId = CategoryId(categoryId)
    private val categoryRead: RestartableRead = RestartableRead(::readCategory)
    private var isLeaving: Boolean = false

    override fun onIntent(intent: EditCategoryIntent) {
        if (isLeaving) return
        when (intent) {
            is EditCategoryIntent.FormChanged -> updateEditing { copy(form = form.after(intent.change)) }
            is EditCategoryIntent.SaveClicked -> saveChanges(intent.name)
            EditCategoryIntent.RetryClicked -> readAgain()
            is EditCategoryIntent.ExitIntent -> onExitIntent(intent)
        }
    }

    private fun onExitIntent(intent: EditCategoryIntent.ExitIntent) {
        when (intent) {
            EditCategoryIntent.BackClicked -> sendEffect(EditCategoryEffect.NavigateBack)

            is EditCategoryIntent.FormBackClicked -> leaveOrAsk(intent.name)

            EditCategoryIntent.LeaveConfirmed -> leave()

            EditCategoryIntent.DeleteClicked -> {
                categoryRead.restartIfStopped()
                updateEditing { if (form.saving.isRunning) this else copy(sheet = EditCategorySheet.Delete()) }
            }

            EditCategoryIntent.DeleteConfirmed -> deleteForGood()

            EditCategoryIntent.SheetDismissed -> updateEditing { if (isDeleting) this else copy(sheet = null) }
        }
    }

    private fun readCategory(): Job = combine(
        categoryRepository.all(),
        movementCountsRepository.movementCounts(),
    ) { categories: List<Category>, counts: MovementCounts ->
        val edited: Category? = categories.firstOrNull { category: Category -> category.categoryId == editedId }
        edited to (counts.byCategory[editedId] ?: 0)
    }
        .onEach { [edited: Category?, movementCount: Int] ->
            updateState { copy(page = page.afterReading(edited, movementCount)) }
        }
        .launchSafeIn(
            onError = {
                updateState { copy(page = page.afterFailedRead()) }
                null
            },
        )

    private fun readAgain() {
        if (currentState.page != EditCategoryPage.Unreadable(isRetrying = false)) return
        updateState { copy(page = EditCategoryPage.Unreadable(isRetrying = true)) }
        categoryRead.restartIfStopped()
    }

    private fun leaveOrAsk(name: String) {
        val form: CategoryFormUi? = editing()?.form?.withName(name)
        when {
            form?.saving?.isRunning == true -> Unit
            form?.hasChanges == true -> updateEditing { copy(form = form, sheet = EditCategorySheet.LeaveUnsaved) }
            else -> sendEffect(EditCategoryEffect.NavigateBack)
        }
    }

    private fun leave() {
        if (editing()?.sheet != EditCategorySheet.LeaveUnsaved) return
        isLeaving = true
        updateEditing { copy(sheet = null) }
        sendEffect(EditCategoryEffect.NavigateBack)
    }

    private fun saveChanges(name: String) {
        val page: EditCategoryPage.Editing = editing() ?: return
        val form: CategoryFormUi = page.form.withName(name)
        if (page.sheet != null || form.saving.isRunning || !form.hasChanges) return
        updateEditing { copy(form = form.copy(saving = form.saving.started())) }
        launchSafe(onError = ::tellSaveFailure) {
            updateCategory(editedId, form.edited)
            sendEffect(EditCategoryEffect.CategorySaved)
        }
    }

    private fun tellSaveFailure(error: DomainException): EditCategoryEffect? {
        updateEditing { copy(form = form.copy(saving = form.saving.failedWith(error.toCategoryWriteFailure()))) }
        if (error is DomainException.NotFound) updateState { copy(page = EditCategoryPage.Gone) }
        return null
    }

    private fun deleteForGood() {
        val page: EditCategoryPage.Editing? = editing()
        val attempt: WriteAttempt? = (page?.sheet as? EditCategorySheet.Delete)?.attempt
        if (page == null || attempt == null || attempt.isRunning) return
        updateEditing { copy(sheet = EditCategorySheet.Delete(attempt.started())) }
        launchSafe(
            onError = {
                val failed: EditCategorySheet =
                    EditCategorySheet.Delete(attempt.failedWith(CategoryWriteFailure.NotWritten))
                updateEditing { copy(sheet = failed) }
                null
            },
        ) {
            deleteCategory(editedId)
            sendEffect(EditCategoryEffect.CategoryDeleted(page.form.start.name))
        }
    }

    private fun editing(): EditCategoryPage.Editing? = currentState.page as? EditCategoryPage.Editing

    private fun updateEditing(change: EditCategoryPage.Editing.() -> EditCategoryPage.Editing) {
        updateState {
            when (page) {
                is EditCategoryPage.Editing -> copy(page = page.change())
                EditCategoryPage.Loading, EditCategoryPage.Gone, is EditCategoryPage.Unreadable -> this
            }
        }
    }
}
