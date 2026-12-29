package com.emm.justchill.feature.home

import com.emm.justchill.core.ui.navigation.AppRoute
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.FormRoute
import kotlinx.serialization.Serializable
import kotlin.reflect.KClass

@Serializable
data object HomeRoute : BottomBarRoute

@Serializable
data object SearchRoute : AppRoute

@Serializable
data object LimitPadRoute : FormRoute

val homeRoutes: List<KClass<out AppRoute>> = listOf(
    HomeRoute::class,
    SearchRoute::class,
    LimitPadRoute::class,
)
