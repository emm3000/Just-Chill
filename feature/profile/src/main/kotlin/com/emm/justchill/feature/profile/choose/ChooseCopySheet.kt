package com.emm.justchill.feature.profile.choose

import com.emm.justchill.feature.profile.replace.ReplaceQuestion

sealed interface ChooseCopySheet {

    data object None : ChooseCopySheet

    data class Replace(val question: ReplaceQuestion) : ChooseCopySheet

    data class Refused(val refused: RefusedCopy) : ChooseCopySheet

    data object CloudConsent : ChooseCopySheet
}
