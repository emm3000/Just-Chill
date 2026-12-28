package com.emm.justchill.feature.category

import com.emm.justchill.feature.category.addcategory.AddCategoryViewModel
import com.emm.justchill.feature.category.categories.CategoriesViewModel
import com.emm.justchill.feature.category.editcategory.EditCategoryViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val categoryModule: Module = module {

    viewModelOf(::CategoriesViewModel)

    viewModel { parameters ->
        AddCategoryViewModel(
            createCategory = get(),
            initialType = parameters.get(),
            initialName = parameters.get(),
        )
    }

    viewModel { parameters ->
        EditCategoryViewModel(
            categoryRepository = get(),
            movementCountsRepository = get(),
            updateCategory = get(),
            deleteCategory = get(),
            categoryId = parameters.get(),
        )
    }
}
