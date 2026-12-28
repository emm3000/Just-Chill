package com.emm.justchill.feature.profile

sealed interface ProfileDialog {

    data object None : ProfileDialog

    data object DeleteAccount : ProfileDialog

    data object Export : ProfileDialog

    data object Backup : ProfileDialog

    data object Identity : ProfileDialog

    data object Theme : ProfileDialog

    data class Replace(val question: ReplaceQuestion) : ProfileDialog

    data class FileRefused(val reason: RefusedFile) : ProfileDialog
}

internal fun ProfileDialog.needsSession(): Boolean = when (this) {
    ProfileDialog.Backup,
    ProfileDialog.Identity,
    ProfileDialog.DeleteAccount,
    -> true

    ProfileDialog.None,
    ProfileDialog.Export,
    ProfileDialog.Theme,
    is ProfileDialog.Replace,
    is ProfileDialog.FileRefused,
    -> false
}
