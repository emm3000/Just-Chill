package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.core.ui.theme.TagHue

@Composable
fun Callout(icon: ImageVector, text: AnnotatedString, tone: CalloutTone, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val style: TextStyle = LocalEmmType.current.bodyL
    val firstLineHeight: Dp = with(LocalDensity.current) { style.lineHeight.toDp() }
    val hue: TagHue = when (tone) {
        CalloutTone.Information -> colors.blue
        CalloutTone.Warning -> TagHue(ground = colors.warningGround, ink = colors.warning)
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing.s3),
        modifier = modifier
            .fillMaxWidth()
            .background(hue.ground, LocalEmmRadii.current.rS)
            .padding(spacing.s4),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.height(firstLineHeight)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = hue.ink,
                modifier = Modifier.size(spacing.s5),
            )
        }
        Text(text = text, style = style, color = hue.ink, modifier = Modifier.weight(1f))
    }
}

@PreviewAtom
@Composable
private fun CalloutPreview() {
    EmmTheme {
        val spacing: EmmSpacing = LocalEmmSpacing.current
        Column(
            verticalArrangement = Arrangement.spacedBy(spacing.s4),
            modifier = Modifier
                .background(LocalEmmColors.current.bg)
                .padding(spacing.s4),
        ) {
            Callout(
                icon = Icons.Outlined.ArrowDownward,
                text = buildAnnotatedString {
                    append("Gastaste ")
                    withStyle(SpanStyle(fontWeight = FontWeight.W600)) { append("S/ 205.70 menos") }
                    append(" que en noviembre.")
                },
                tone = CalloutTone.Warning,
            )
            Callout(
                icon = Icons.Outlined.Cloud,
                text = AnnotatedString("Tus movimientos viven en este teléfono."),
                tone = CalloutTone.Information,
            )
        }
    }
}
