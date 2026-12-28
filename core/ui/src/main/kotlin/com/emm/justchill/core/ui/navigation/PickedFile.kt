package com.emm.justchill.core.ui.navigation

sealed interface PickedFile {

    class Text(val content: String) : PickedFile

    data object Unreadable : PickedFile

    data object TooLarge : PickedFile
}
