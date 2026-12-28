package com.emm.justchill.feature.category.form

sealed interface CategoryFormChange {

    data class NameTyped(val name: String) : CategoryFormChange

    data class ColorPicked(val colorId: String) : CategoryFormChange

    data class IconPicked(val iconId: String) : CategoryFormChange

    data class IconQueryTyped(val query: String) : CategoryFormChange

    data object IconSearchOpened : CategoryFormChange

    data object IconSearchClosed : CategoryFormChange
}
