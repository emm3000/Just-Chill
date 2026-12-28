package com.emm.justchill.shell

import com.emm.justchill.core.presentation.mvi.UiEffect
import com.emm.justchill.core.ui.navigation.AppRoute

internal sealed interface UndoNoticeEffect : UiEffect {

    data class OpenPage(val route: AppRoute) : UndoNoticeEffect

    data object SayUndoFailed : UndoNoticeEffect
}
