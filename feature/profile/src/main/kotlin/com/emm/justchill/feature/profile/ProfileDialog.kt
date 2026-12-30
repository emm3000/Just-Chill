package com.emm.justchill.feature.profile


sealed interface ProfileDialog {

    data object None : ProfileDialog

    data object Export : ProfileDialog

    data object Theme : ProfileDialog
}
