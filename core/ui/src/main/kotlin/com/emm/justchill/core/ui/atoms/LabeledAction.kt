package com.emm.justchill.core.ui.atoms

import androidx.compose.runtime.Immutable

@Immutable
data class LabeledAction(val label: String, val onClick: () -> Unit)
