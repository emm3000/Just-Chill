package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
fun NoticeBlock(
    title: String,
    text: String,
    tone: NoticeBlockTone,
    modifier: Modifier = Modifier,
    action: NoticeBlockAction? = null,
) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val type: EmmType = LocalEmmType.current
    val ground: Color = when (tone) {
        NoticeBlockTone.Warning -> colors.warningGround
        NoticeBlockTone.Danger -> colors.dangerGround
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing.s3),
        modifier = modifier.blockGround(ground),
    ) {
        StatusIcon(tone)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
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
            if (action != null) {
                InlineAction(
                    action = LabeledAction(label = action.label, onClick = action.onClick),
                    isBusy = action.isBusy,
                )
            }
        }
    }
}

@Composable
private fun StatusIcon(tone: NoticeBlockTone) {
    val colors: EmmColors = LocalEmmColors.current

    Icon(
        imageVector = when (tone) {
            NoticeBlockTone.Warning -> Icons.Rounded.Warning
            NoticeBlockTone.Danger -> Icons.Rounded.Error
        },
        contentDescription = null,
        tint = when (tone) {
            NoticeBlockTone.Warning -> colors.warning
            NoticeBlockTone.Danger -> colors.danger
        },
        modifier = Modifier.size(LocalEmmSpacing.current.s6),
    )
}

@PreviewAtom
@Composable
private fun NoticeBlockPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5)) {
            NoticeBlock(
                title = "Tu copia tiene 12 días",
                text = "Si pierdes el teléfono, pierdes lo que anotaste desde el 15 de diciembre.",
                tone = NoticeBlockTone.Warning,
                action = NoticeBlockAction(label = "Hacer una copia", isBusy = false, onClick = {}),
            )
            NoticeBlock(
                title = "No se pudo subir",
                text = "Tu copia anterior es del 15 de diciembre. Vuelve a intentar.",
                tone = NoticeBlockTone.Danger,
            )
        }
    }
}
