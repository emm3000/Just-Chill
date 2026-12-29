package com.emm.justchill.feature.home.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.OutdatedRowsNotice
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun OutdatedPageNotice(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    isLimitUnreadable: Boolean = false,
    isRetrying: Boolean = false,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    OutdatedRowsNotice(
        text = if (isLimitUnreadable) {
            "No pudimos volver a leer tus movimientos ni tu límite."
        } else {
            "No pudimos volver a leer tus movimientos."
        },
        isRetrying = isRetrying,
        onRetry = onRetry,
        modifier = modifier.padding(horizontal = spacing.s5, vertical = spacing.s2),
    )
}
