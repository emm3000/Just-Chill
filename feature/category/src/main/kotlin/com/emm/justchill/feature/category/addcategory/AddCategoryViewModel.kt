package com.emm.justchill.feature.category.addcategory

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.domain.category.CreateCategoryUseCase
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.feature.category.form.CategoryFormUi
import com.emm.justchill.feature.category.form.toCategoryWriteFailure

private const val FIRST_ICON: String = "food"
private const val FIRST_COLOR: String = "blue"

class AddCategoryViewModel(
    private val createCategory: CreateCategoryUseCase,
    initialType: CategoryType,
    initialName: String,
) : MviViewModel<AddCategoryUiState, AddCategoryIntent, AddCategoryEffect>(
    AddCategoryUiState(
        categoryType = initialType,
        form = CategoryFormUi(
            start = CategoryUpdate(name = initialName, icon = FIRST_ICON, color = FIRST_COLOR),
        ),
    ),
) {

    private var isLeaving: Boolean = false

    override fun onIntent(intent: AddCategoryIntent) {
        if (isLeaving) return
        when (intent) {
            is AddCategoryIntent.FormChanged -> updateState { copy(form = form.after(intent.change)) }
            is AddCategoryIntent.SaveClicked -> saveCategory(intent.name)
            is AddCategoryIntent.BackClicked -> leaveOrAsk(intent.name)
            AddCategoryIntent.LeaveConfirmed -> leave()
            AddCategoryIntent.LeaveDismissed -> updateState { copy(isLeaveAsked = false) }
        }
    }

    private fun leaveOrAsk(name: String) {
        val form: CategoryFormUi = currentState.form.withName(name)
        when {
            form.saving.isRunning -> Unit
            form.hasChanges -> updateState { copy(form = form, isLeaveAsked = true) }
            else -> sendEffect(AddCategoryEffect.NavigateBack)
        }
    }

    private fun leave() {
        if (!currentState.isLeaveAsked) return
        isLeaving = true
        updateState { copy(isLeaveAsked = false) }
        sendEffect(AddCategoryEffect.NavigateBack)
    }

    private fun saveCategory(name: String) {
        val form: CategoryFormUi = currentState.form.withName(name)
        if (currentState.isLeaveAsked || form.saving.isRunning) return
        updateState { copy(form = form.copy(saving = form.saving.started())) }
        launchSafe(onError = ::tellFailure) {
            val created: Category = createCategory(
                name = form.name,
                icon = form.iconId,
                color = form.colorId,
                categoryType = currentState.categoryType,
            )
            sendEffect(AddCategoryEffect.CategorySaved(created))
        }
    }

    private fun tellFailure(error: DomainException): AddCategoryEffect? {
        updateState { copy(form = form.copy(saving = form.saving.failedWith(error.toCategoryWriteFailure()))) }
        return null
    }
}
