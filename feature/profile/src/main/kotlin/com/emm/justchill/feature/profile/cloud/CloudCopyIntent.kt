package com.emm.justchill.feature.profile.cloud

import com.emm.justchill.core.presentation.mvi.UiIntent

sealed interface CloudCopyIntent : UiIntent {
    data object PageResumed : CloudCopyIntent
    data object PagePaused : CloudCopyIntent
    data object CopyClicked : CloudCopyIntent
    data object ReadAgainClicked : CloudCopyIntent
    data object BackFromSignIn : CloudCopyIntent
    data object ConsentReviewed : CloudCopyIntent
    data object ConsentGiven : CloudCopyIntent
    data object ConsentPostponed : CloudCopyIntent
}
