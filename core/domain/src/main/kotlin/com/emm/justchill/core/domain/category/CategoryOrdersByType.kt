package com.emm.justchill.core.domain.category

import com.emm.justchill.core.domain.shared.YearMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
fun GetCategoryOrderUseCase.ordersByType(today: Flow<LocalDate>): Flow<Map<CategoryType, CategoryOrder>> = today
    .map(YearMonth::of)
    .distinctUntilChanged()
    .flatMapLatest { month: YearMonth ->
        val orders: List<Flow<Pair<CategoryType, CategoryOrder>>> = CategoryType.entries.map { type: CategoryType ->
            invoke(type, month).map { order: CategoryOrder -> type to order }
        }
        combine(orders) { read: Array<Pair<CategoryType, CategoryOrder>> -> read.toMap() }
    }
