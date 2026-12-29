package com.emm.justchill.feature.category.form

import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.presentation.category.AppIconCatalog
import com.emm.justchill.core.presentation.category.CategoryIcon

data class CategoryFormUi(
    val start: CategoryUpdate,
    val draft: CategoryDraft = CategoryDraft(),
    val iconQuery: String? = null,
    val saving: WriteAttempt = WriteAttempt(),
    val rewriteCount: Int = 0,
) {

    val name: String get() = draft.name ?: start.name

    val iconId: String get() = draft.iconId ?: start.icon

    val colorId: String get() = draft.colorId ?: start.color

    val isNamed: Boolean get() = name.isNotBlank()

    val previewName: String get() = if (isNamed) name.trim() else "Tu categoría"

    val canBeTyped: Boolean get() = !saving.isRunning

    val hasChanges: Boolean
        get() = name.trim() != start.name.trim() || iconId != start.icon || colorId != start.color

    val edited: CategoryUpdate get() = CategoryUpdate(name = name, icon = iconId, color = colorId)

    val offeredIcons: List<CategoryIcon>
        get() = if (iconQuery.isNullOrBlank()) {
            AppIconCatalog.catalog.sortedByDescending { icon: CategoryIcon -> icon.id == start.icon }
        } else {
            AppIconCatalog.search(iconQuery)
        }

    fun withStart(start: CategoryUpdate): CategoryFormUi {
        val renewed: CategoryFormUi = copy(start = start)
        return if (renewed.name == name) renewed else renewed.copy(rewriteCount = rewriteCount + 1)
    }

    fun withName(name: String): CategoryFormUi = if (name == this.name) this else withDraft(draft.copy(name = name))

    fun after(change: CategoryFormChange): CategoryFormUi = when (change) {
        is CategoryFormChange.Typing -> afterTyping(change)
        is CategoryFormChange.Tap -> if (saving.isRunning) this else afterTap(change)
    }

    private fun afterTyping(change: CategoryFormChange.Typing): CategoryFormUi = when (change) {
        is CategoryFormChange.NameTyped -> withName(change.name)
        is CategoryFormChange.IconQueryTyped -> if (iconQuery == null) this else copy(iconQuery = change.query)
    }

    private fun afterTap(change: CategoryFormChange.Tap): CategoryFormUi = when (change) {
        is CategoryFormChange.ColorPicked -> withDraft(draft.copy(colorId = change.colorId))
        is CategoryFormChange.IconPicked -> withDraft(draft.copy(iconId = change.iconId))
        CategoryFormChange.IconSearchOpened -> copy(iconQuery = "")
        CategoryFormChange.IconSearchClosed -> copy(iconQuery = null)
    }

    private fun withDraft(draft: CategoryDraft): CategoryFormUi = copy(draft = draft, saving = saving.withoutFailure())
}
