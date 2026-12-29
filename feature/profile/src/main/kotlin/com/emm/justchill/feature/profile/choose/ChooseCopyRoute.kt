package com.emm.justchill.feature.profile.choose

import com.emm.justchill.core.ui.navigation.NoticeFreeRoute
import kotlinx.serialization.Serializable

@Serializable
data class ChooseCopyRoute(val isAfterSignIn: Boolean = false) : NoticeFreeRoute
