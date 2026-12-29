package com.emm.justchill.feature.loan.addloan

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.atoms.InlineAction
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.feature.loan.PadLine
import com.emm.justchill.feature.loan.padLineHeight

private val RetryHeight: Dp = 52.dp

@Composable
internal fun unreadPeopleNoticeHeight(): Dp = padLineHeight() + RetryHeight

@Composable
internal fun UnreadPeopleNotice(isRetrying: Boolean, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        PadLine(
            text = "No pudimos leer con quién tienes deudas",
            ink = LocalEmmColors.current.warning,
            isAnnounced = true,
        )
        InlineAction(
            action = LabeledAction(label = "Reintentar", onClick = onRetry),
            isBusy = isRetrying,
            modifier = Modifier.height(RetryHeight),
        )
    }
}

@PreviewAtom
@Composable
private fun UnreadPeopleNoticePreview() {
    EmmTheme { UnreadPeopleNotice(isRetrying = false, onRetry = {}) }
}
