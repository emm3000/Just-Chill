package com.emm.justchill.core.ui.navigation

import androidx.navigation3.runtime.NavKey

interface AppRoute : NavKey

interface FormRoute : AppRoute

interface FormAwaitingResultRoute : FormRoute

interface BottomBarRoute : AppRoute
