package com.emm.justchill.core.ui.atoms

import androidx.compose.runtime.Immutable

sealed interface HeaderExit {

    val onClick: () -> Unit

    @Immutable
    data class Back(override val onClick: () -> Unit) : HeaderExit

    @Immutable
    data class Close(override val onClick: () -> Unit) : HeaderExit
}
