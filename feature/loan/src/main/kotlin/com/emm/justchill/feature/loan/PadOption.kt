package com.emm.justchill.feature.loan

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector

@Immutable
internal data class PadOption(
    val label: String,
    val spokenLabel: String,
    val spokenAction: String?,
    val icon: ImageVector,
    val onClick: () -> Unit,
    val isNote: Boolean = false,
)
