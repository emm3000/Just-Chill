package com.emm.justchill.feature.profile

import com.emm.justchill.core.ui.navigation.AppRoute
import com.emm.justchill.feature.profile.drive.DriveCopyRoute
import com.emm.justchill.feature.profile.privacy.PrivacyPolicyRoute
import kotlinx.serialization.Serializable
import kotlin.reflect.KClass

@Serializable
data object ProfileRoute : AppRoute

val profileRoutes: List<KClass<out AppRoute>> = listOf(
    ProfileRoute::class,
    PrivacyPolicyRoute::class,
    BringCopyRoute::class,
    DriveCopyRoute::class,
)
