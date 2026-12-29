package com.emm.justchill.feature.category.categories

import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.MovementCountsRepository
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach

class CategoriesViewModel(
    private val categoryRepository: CategoryRepository,
    private val movementCountsRepository: MovementCountsRepository,
) : MviViewModel<CategoriesUiState, CategoriesIntent, CategoriesEffect>(CategoriesUiState()) {

    private val categoriesRead: RestartableRead = RestartableRead(::readCategories)

    override fun onIntent(intent: CategoriesIntent) {
        when (intent) {
            is CategoriesIntent.TypePicked -> updateState { copy(shownType = intent.type) }

            CategoriesIntent.ScreenShown, CategoriesIntent.RetryClicked -> readAgainIfStopped()

            CategoriesIntent.AddCategoryClicked -> {
                sendEffect(CategoriesEffect.NavigateToAddCategory(currentState.shownType))
            }

            is CategoriesIntent.CategoryClicked -> sendEffect(CategoriesEffect.NavigateToCategory(intent.categoryId))
        }
    }

    private fun readCategories(): Job = combine(
        categoryRepository.all(),
        movementCountsRepository.movementCounts(),
        ::CountedCategories,
    )
        .onEach { counted: CountedCategories -> updateState { copy(counted = counted, hasFailedRead = false) } }
        .launchSafeIn(
            onError = {
                updateState { copy(hasFailedRead = true) }
                null
            },
        )

    private fun readAgainIfStopped() {
        if (currentState.page == CategoriesPageUi.Unreadable) {
            updateState { copy(counted = null, hasFailedRead = false) }
        }
        categoriesRead.restartIfStopped()
    }
}
