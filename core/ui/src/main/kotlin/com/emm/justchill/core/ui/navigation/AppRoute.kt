package com.emm.justchill.core.ui.navigation

import androidx.navigation3.runtime.NavKey

interface AppRoute : NavKey

interface NoticeFreeRoute : AppRoute

interface CaptureRoute : NoticeFreeRoute

interface BottomBarRoute : AppRoute
