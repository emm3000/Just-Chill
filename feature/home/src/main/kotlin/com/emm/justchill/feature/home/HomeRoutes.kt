package com.emm.justchill.feature.home

import com.emm.justchill.core.ui.navigation.AppRoute
import kotlinx.serialization.Serializable
import kotlin.reflect.KClass

@Serializable
data object HomeRoute : AppRoute

val homeRoutes: List<KClass<out AppRoute>> = listOf(
    HomeRoute::class,
)
