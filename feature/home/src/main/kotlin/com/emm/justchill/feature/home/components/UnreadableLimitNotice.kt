package com.emm.justchill.feature.home.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.NoticeBlock
import com.emm.justchill.core.ui.atoms.NoticeBlockAction
import com.emm.justchill.core.ui.atoms.NoticeBlockTone

@Composable
internal fun UnreadableLimitNotice(isRetrying: Boolean, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    NoticeBlock(
        title = "No pudimos leer tu límite",
        text = "Tus movimientos sí están aquí.",
        tone = NoticeBlockTone.Warning,
        action = NoticeBlockAction(label = "Reintentar", isBusy = isRetrying, onClick = onRetry),
        modifier = modifier,
    )
}
