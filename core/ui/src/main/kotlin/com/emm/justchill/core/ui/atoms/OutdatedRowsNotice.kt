package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
fun OutdatedRowsNotice(text: String, isRetrying: Boolean, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    NoticeBlock(
        title = "Puede que falte lo último",
        text = text,
        tone = NoticeBlockTone.Warning,
        action = LabeledAction(label = RETRY_LABEL, onClick = onRetry),
        isActionBusy = isRetrying,
        modifier = modifier,
    )
}

@PreviewAtom
@Composable
private fun OutdatedRowsNoticePreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5)) {
            OutdatedRowsNotice(text = "No pudimos volver a leer tus deudas.", isRetrying = false, onRetry = {})
        }
    }
}
