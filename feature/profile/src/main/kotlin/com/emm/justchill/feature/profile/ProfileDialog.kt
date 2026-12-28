package com.emm.justchill.feature.profile

import com.emm.justchill.feature.profile.replace.ReplaceQuestion

sealed interface ProfileDialog {

    data object None : ProfileDialog

    data object Export : ProfileDialog

    data object CloudConsent : ProfileDialog

    data object Theme : ProfileDialog

    data class Replace(val question: ReplaceQuestion) : ProfileDialog

    data class FileRefused(val reason: RefusedFile) : ProfileDialog
}
