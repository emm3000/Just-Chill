package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.preview.PreviewRedmi15CWidth
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmRadii
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

val CtaHeight: Dp = 52.dp

internal val CtaSpinnerStroke: Dp = 2.dp

private const val CTA_LABEL_MAX_LINES: Int = 3

enum class CtaInteraction {
    Enabled,
    Disabled,
    Loading,
}

@Composable
fun StickyCTA(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sublabel: String? = null,
    tone: CtaTone = CtaTone.Neutral,
    interaction: CtaInteraction = CtaInteraction.Enabled,
) {
    val colors: EmmColors = LocalEmmColors.current
    val radii: EmmRadii = LocalEmmRadii.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val type: EmmType = LocalEmmType.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }

    val interactive: Boolean = interaction == CtaInteraction.Enabled

    val (bgColor, fgColor) = when {
        !interactive -> colors.surface1 to colors.textTertiary
        tone == CtaTone.Pos -> colors.success to colors.bg
        else -> colors.textPrimary to colors.bg
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Hairline()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.s4)
                .padding(top = spacing.s3, bottom = spacing.s4)
                .heightIn(min = CtaHeight)
                .clip(radii.rS)
                .background(bgColor)
                .indication(interactionSource, ripple(color = fgColor))
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = interactive,
                    role = Role.Button,
                    onClick = onClick,
                )
                .padding(horizontal = spacing.s4, vertical = spacing.s1),
            contentAlignment = Alignment.Center,
        ) {
            if (interaction == CtaInteraction.Loading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.s2),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(spacing.s4),
                        color = fgColor,
                        strokeWidth = CtaSpinnerStroke,
                    )
                    CtaLabel(text = label, color = fgColor, modifier = Modifier.weight(1f, fill = false))
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CtaLabel(text = label, color = fgColor)
                    if (sublabel != null) {
                        Text(
                            text = sublabel,
                            style = type.caption,
                            color = fgColor.copy(alpha = 0.65f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CtaLabel(text: String, color: Color, modifier: Modifier = Modifier) {
    val style: TextStyle = LocalEmmType.current.titleM
    val measurer: TextMeasurer = rememberTextMeasurer()

    BoxWithConstraints(modifier = modifier) {
        val isWrapped: Boolean = measurer.measure(text, style, softWrap = false).size.width > constraints.maxWidth

        Text(
            text = text,
            style = style,
            color = color,
            textAlign = if (isWrapped) TextAlign.Center else TextAlign.Start,
            maxLines = CTA_LABEL_MAX_LINES,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview
@PreviewRedmi15CWidth
@Composable
private fun StickyCTAPreview() {
    EmmTheme {
        val colors: EmmColors = LocalEmmColors.current
        Column(modifier = Modifier.background(colors.bg)) {
            StickyCTA(label = "Guardar", onClick = {}, sublabel = "S/ 120.00")
            StickyCTA(label = "Guardar", onClick = {}, interaction = CtaInteraction.Disabled)
            StickyCTA(label = "Crear «Cuidado personal, salud y seguros»", onClick = {})
        }
    }
}
