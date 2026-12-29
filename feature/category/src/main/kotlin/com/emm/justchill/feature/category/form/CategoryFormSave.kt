package com.emm.justchill.feature.category.form

import androidx.compose.runtime.Immutable

@Immutable
internal data class CategoryFormSave(val label: String, val canSave: Boolean, val onSave: (name: String) -> Unit)
