package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
fun FailureLine(message: String?, failureCount: Int, modifier: Modifier = Modifier) {
    val toldMessage: String? = rememberFailureToldOncePerCount(message, failureCount)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                liveRegion = LiveRegionMode.Polite
                if (toldMessage != null) contentDescription = toldMessage
            },
    ) {
        if (message != null) {
            Text(
                text = message,
                style = LocalEmmType.current.titleM,
                color = LocalEmmColors.current.danger,
                modifier = Modifier.semantics { hideFromAccessibility() },
            )
        }
    }
}

@PreviewAtom
@Composable
private fun FailureLinePreview() {
    EmmTheme {
        Box(modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5)) {
            FailureLine(message = "No se guardó. Toca la categoría otra vez", failureCount = 1)
        }
    }
}
