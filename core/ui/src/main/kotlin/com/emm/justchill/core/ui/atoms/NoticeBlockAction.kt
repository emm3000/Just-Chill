package com.emm.justchill.core.ui.atoms

import androidx.compose.runtime.Immutable

@Immutable
data class NoticeBlockAction(val label: String, val isBusy: Boolean, val onClick: () -> Unit)
