package com.emm.justchill.feature.report

import com.emm.justchill.core.ui.navigation.AppRoute
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import kotlinx.serialization.Serializable
import kotlin.reflect.KClass

@Serializable
data object ReportRoute : BottomBarRoute

@Serializable
data class CategoryReportRoute(
    val categoryId: String?,
    val categoryName: String,
    val year: Int,
    val monthNumber: Int,
) : AppRoute

val reportRoutes: List<KClass<out AppRoute>> = listOf(ReportRoute::class, CategoryReportRoute::class)
