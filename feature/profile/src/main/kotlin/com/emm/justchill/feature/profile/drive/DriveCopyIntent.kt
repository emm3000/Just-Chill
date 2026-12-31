package com.emm.justchill.feature.profile.drive

import com.emm.justchill.core.presentation.mvi.UiIntent

sealed interface DriveCopyIntent : UiIntent {
    data object ScreenShown : DriveCopyIntent
    data object RetryClicked : DriveCopyIntent
    data object ConnectClicked : DriveCopyIntent
    data object GoogleClosed : DriveCopyIntent
    data object CopyNowClicked : DriveCopyIntent
    data object TurnOffClicked : DriveCopyIntent
    data object DeleteClicked : DriveCopyIntent
    data object DeletionConfirmed : DriveCopyIntent
    data object DeletionDismissed : DriveCopyIntent
}
