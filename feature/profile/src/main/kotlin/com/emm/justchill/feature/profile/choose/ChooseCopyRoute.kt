package com.emm.justchill.feature.profile.choose

import com.emm.justchill.core.ui.navigation.AppRoute
import kotlinx.serialization.Serializable

@Serializable
data class ChooseCopyRoute(val isAfterSignIn: Boolean = false) : AppRoute
