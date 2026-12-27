package com.emm.justchill.feature.report.components

import androidx.compose.runtime.Composable

internal data class BarRowItem(
    val spokenText: String,
    val fraction: Float,
    val amountText: String,
    val percentText: String? = null,
    val isCurrentMonth: Boolean = false,
    val name: @Composable () -> Unit,
)
