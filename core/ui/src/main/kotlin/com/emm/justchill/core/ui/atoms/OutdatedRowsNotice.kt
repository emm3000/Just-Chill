package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
fun OutdatedRowsNotice(text: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val type: EmmType = LocalEmmType.current

    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing.s3),
        modifier = modifier.blockGround(colors.warningGround),
    ) {
        Icon(
            imageVector = Icons.Rounded.Warning,
            contentDescription = null,
            tint = colors.warning,
            modifier = Modifier.size(spacing.s6),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Puede que falte lo último",
                style = type.titleM,
                color = colors.textPrimary,
                modifier = Modifier.semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                },
            )
            Text(
                text = text,
                style = type.bodyL,
                color = colors.textSecondary,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            InlineAction(action = LabeledAction(label = RETRY_LABEL, onClick = onRetry))
        }
    }
}

@PreviewAtom
@Composable
private fun OutdatedRowsNoticePreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5)) {
            OutdatedRowsNotice(text = "No pudimos volver a leer tus deudas.", onRetry = {})
        }
    }
}
