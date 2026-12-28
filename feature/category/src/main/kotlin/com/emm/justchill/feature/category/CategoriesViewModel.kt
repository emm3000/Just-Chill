package com.emm.justchill.feature.category

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.category.DeleteCategoryUseCase
import com.emm.justchill.core.domain.category.UpdateCategoryUseCase
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.error.toUserMessage
import com.emm.justchill.core.presentation.mvi.MviViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach

class CategoriesViewModel(
    categoryRepository: CategoryRepository,
    transactionRepository: TransactionRepository,
    private val updateCategory: UpdateCategoryUseCase,
    private val deleteCategory: DeleteCategoryUseCase,
) : MviViewModel<CategoriesUiState, CategoriesIntent, CategoriesEffect>(CategoriesUiState()) {

    private var untoldReadFailure: String? = null

    init {
        combine(
            categoryRepository.all(),
            transactionRepository.fetchAllWithCategory(),
        ) { categories, transactions ->
            val countByCategory = transactions
                .mapNotNull { it.category?.categoryId }
                .groupingBy { it }
                .eachCount()
            val uncategorizedSpend = transactions.count {
                it.category == null && it.type == TransactionType.Spend
            }
            Triple(categories, countByCategory, uncategorizedSpend)
        }
            .onEach { (categories, countByCategory, uncategorizedSpend) ->
                updateState {
                    copy(
                        isLoaded = true,
                        categories = categories,
                        txCountByCategory = countByCategory,
                        uncategorizedSpendCount = uncategorizedSpend,
                    )
                }
            }
            .launchSafeIn(
                onError = { e ->
                    updateState { copy(hasReadFailed = true) }
                    tellOrKeepReadFailure(e.toUserMessage())
                    null
                },
            )
    }

    override fun onIntent(intent: CategoriesIntent) {
        when (intent) {
            is CategoriesIntent.OnEditClick -> updateState { copy(edit = CategoryEditUi(intent.category)) }
            is CategoriesIntent.OnEditNameChange -> updateEdit { copy(name = intent.value, failureMessage = null) }
            CategoriesIntent.OnEditDismiss -> if (currentState.edit?.isSaving == false) closeEdit()
            CategoriesIntent.OnEditConfirm -> confirmEdit()
            is CategoriesIntent.OnDeleteClick -> askToDelete(intent.category)
            CategoriesIntent.OnDeleteDismiss -> closeDelete()
            CategoriesIntent.OnDeleteConfirm -> confirmDelete()
        }
    }

    private fun updateEdit(reducer: CategoryEditUi.() -> CategoryEditUi) {
        updateState { copy(edit = edit?.reducer()) }
    }

    private fun confirmEdit() {
        val edit: CategoryEditUi = currentState.edit ?: return
        if (edit.isSaving) return
        updateEdit { copy(isSaving = true, failureMessage = null) }
        launchSafe(
            onError = { error: DomainException ->
                updateEdit { withFailure(error.toUserMessage()) }
                null
            },
        ) {
            updateCategory(
                categoryId = edit.category.categoryId,
                categoryUpsert = CategoryUpsert(
                    categoryId = edit.category.categoryId,
                    name = edit.name,
                    icon = edit.category.icon,
                    color = edit.category.color,
                    categoryType = edit.category.categoryType,
                ),
            )
            closeEdit()
        }
    }

    private fun closeEdit() {
        updateState { copy(edit = null) }
        tellUntoldReadFailure()
    }

    private fun askToDelete(category: Category) {
        if (currentState.edit?.isSaving == true) return
        updateState { copy(edit = null, pendingDelete = category) }
    }

    private fun closeDelete() {
        updateState { copy(pendingDelete = null) }
        tellUntoldReadFailure()
    }

    private fun tellOrKeepReadFailure(message: String) {
        if (currentState.edit != null) {
            untoldReadFailure = message
            return
        }
        sendEffect(CategoriesEffect.ShowMessage(message))
    }

    private fun tellUntoldReadFailure() {
        val message: String = untoldReadFailure ?: return
        untoldReadFailure = null
        sendEffect(CategoriesEffect.ShowMessage(message))
    }

    private fun confirmDelete(): Job = launchSafe(
        onError = { error: DomainException ->
            closeDelete()
            CategoriesEffect.ShowMessage(error.toUserMessage())
        },
    ) {
        val target: Category = currentState.pendingDelete ?: return@launchSafe
        deleteCategory(target.categoryId)
        closeDelete()
    }
}
