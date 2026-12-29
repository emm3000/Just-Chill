package com.emm.justchill.feature.category

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.category.toSelectable
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.CreatedCategory
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.feature.category.addcategory.AddCategoryEffect
import com.emm.justchill.feature.category.addcategory.AddCategoryScreen
import com.emm.justchill.feature.category.addcategory.AddCategoryUiState
import com.emm.justchill.feature.category.addcategory.AddCategoryViewModel
import com.emm.justchill.feature.category.categories.CategoriesEffect
import com.emm.justchill.feature.category.categories.CategoriesIntent
import com.emm.justchill.feature.category.categories.CategoriesScreen
import com.emm.justchill.feature.category.categories.CategoriesUiState
import com.emm.justchill.feature.category.categories.CategoriesViewModel
import com.emm.justchill.feature.category.editcategory.EditCategoryEffect
import com.emm.justchill.feature.category.editcategory.EditCategoryScreen
import com.emm.justchill.feature.category.editcategory.EditCategoryUiState
import com.emm.justchill.feature.category.editcategory.EditCategoryViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

fun EntryProviderScope<NavKey>.categoryEntries(bindings: NavHostBindings) {
    val tellDone: (String) -> Unit = { message: String ->
        bindings.showMessage(message, EmmSnackbarTone.Success, isWorthReadingLater = false)
    }

    entry<CategoriesListRoute> { CategoriesEntry(nav = rememberAppNavigator(bindings.tabStacks)) }

    entry<CategoryRoute> { key: CategoryRoute ->
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        AddCategoryEntry(
            route = key,
            onCreate = { created: Category ->
                if (key.forMovement != null) {
                    nav.popToFormAwaitingResult()?.let { form ->
                        bindings.results.createdCategory.post(CreatedCategory(created.toSelectable(), form))
                    }
                } else {
                    nav.pop()
                    tellDone("Categoría «${created.name}» creada")
                }
            },
            onBack = { nav.pop() },
        )
    }

    entry<EditCategoryRoute> { key: EditCategoryRoute ->
        EditCategoryEntry(
            route = key,
            nav = rememberAppNavigator(bindings.tabStacks),
            onDone = tellDone,
        )
    }
}

@Composable
private fun CategoriesEntry(nav: AppNavigator) {
    val vm: CategoriesViewModel = koinViewModel()
    val state: CategoriesUiState by vm.state.collectAsStateWithLifecycle()

    EffectsWhenResumed(vm.effect) { effect: CategoriesEffect ->
        when (effect) {
            is CategoriesEffect.NavigateToAddCategory -> nav.push(CategoryRoute(initialType = effect.type))
            is CategoriesEffect.NavigateToCategory -> nav.push(EditCategoryRoute(effect.categoryId))
        }
    }
    LaunchedEffect(vm) { vm.onIntent(CategoriesIntent.ScreenShown) }

    CategoriesScreen(state = state, onIntent = vm::onIntent, onBack = { nav.pop() })
}

@Composable
private fun AddCategoryEntry(route: CategoryRoute, onCreate: (Category) -> Unit, onBack: () -> Unit) {
    val vm: AddCategoryViewModel = koinViewModel { parametersOf(route.initialType, route.initialName) }
    val state: AddCategoryUiState by vm.state.collectAsStateWithLifecycle()

    EffectsWhenResumed(vm.effect) { effect: AddCategoryEffect ->
        when (effect) {
            is AddCategoryEffect.CategorySaved -> onCreate(effect.created)
            AddCategoryEffect.NavigateBack -> onBack()
        }
    }

    AddCategoryScreen(
        state = state,
        onIntent = vm::onIntent,
        amountToSave = route.forMovement?.cents?.let(::Money),
    )
}

@Composable
private fun EditCategoryEntry(route: EditCategoryRoute, nav: AppNavigator, onDone: (String) -> Unit) {
    val vm: EditCategoryViewModel = koinViewModel { parametersOf(route.categoryId) }
    val state: EditCategoryUiState by vm.state.collectAsStateWithLifecycle()

    EffectsWhenResumed(vm.effect) { effect: EditCategoryEffect ->
        nav.pop()
        when (effect) {
            EditCategoryEffect.CategorySaved -> onDone("Cambios guardados")
            is EditCategoryEffect.CategoryDeleted -> onDone("Categoría «${effect.name}» borrada")
            EditCategoryEffect.NavigateBack -> Unit
        }
    }

    EditCategoryScreen(state = state, onIntent = vm::onIntent)
}
