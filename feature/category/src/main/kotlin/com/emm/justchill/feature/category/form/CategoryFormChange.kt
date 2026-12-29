package com.emm.justchill.feature.category.form

sealed interface CategoryFormChange {

    sealed interface Typing : CategoryFormChange

    sealed interface Tap : CategoryFormChange

    data class NameTyped(val name: String) : Typing

    data class IconQueryTyped(val query: String) : Typing

    data class ColorPicked(val colorId: String) : Tap

    data class IconPicked(val iconId: String) : Tap

    data object IconSearchOpened : Tap

    data object IconSearchClosed : Tap
}
