package com.emm.justchill.feature.profile.choose

internal class ChooseCopyActions(
    val onBack: () -> Unit,
    val onSignIn: () -> Unit,
    val onChangeIdentity: () -> Unit,
    val onUpdateApp: () -> Unit,
    val onIntent: (ChooseCopyIntent) -> Unit,
)
