package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

private val PillButtonHeight: Dp = 60.dp

private val PillButtonCorner: Dp = PillButtonHeight / 2

private val BusyRingStroke: Dp = 2.dp

internal const val BUSY_STATE: String = "En curso"

@Composable
internal fun PillButton(
    label: String,
    onClick: () -> Unit,
    ground: Color,
    ink: Color,
    state: ButtonState,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val shape: Shape = RoundedCornerShape(PillButtonCorner)
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isFocused: Boolean by interactionSource.collectIsFocusedAsState()
    val isEnabled: Boolean = state == ButtonState.Enabled
    val isBusy: Boolean = state == ButtonState.Busy
    val currentInk: Color = if (isEnabled) ink else colors.textSecondary

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = PillButtonHeight)
            .pillFocusRing(isFocused = isFocused, color = colors.accentInk, corner = PillButtonCorner)
            .clip(shape)
            .background(if (isEnabled) ground else colors.surface2)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = ink),
                enabled = isEnabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { if (isBusy) stateDescription = BUSY_STATE }
            .padding(horizontal = spacing.s4, vertical = spacing.s2),
    ) {
        if (leading == null) {
            LabelWithBusyRing(label = label, ink = currentInk, isBusy = isBusy)
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.s2),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(spacing.s6)) {
                    CompositionLocalProvider(LocalContentColor provides currentInk) {
                        if (isBusy) BusyRing(ink = currentInk) else leading()
                    }
                }
                ButtonLabel(text = label, ink = currentInk, modifier = Modifier.weight(1f, fill = false))
            }
        }
    }
}

@Composable
private fun LabelWithBusyRing(label: String, ink: Color, isBusy: Boolean) {
    Layout(
        content = {
            ButtonLabel(text = label, ink = ink)
            if (isBusy) BusyRing(ink = ink)
        },
        measurePolicy = BusyRingPolicy(gap = LocalEmmSpacing.current.s2),
    )
}

@Composable
private fun ButtonLabel(text: String, ink: Color, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = LocalEmmType.current.action,
        color = ink,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}

@Composable
private fun BusyRing(ink: Color) {
    CircularProgressIndicator(
        color = ink,
        strokeWidth = BusyRingStroke,
        modifier = Modifier.clearAndSetSemantics {}.size(LocalEmmSpacing.current.s4),
    )
}

private data class BusyRingPolicy(private val gap: Dp) : MeasurePolicy {

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val loose: Constraints = constraints.copy(minWidth = 0, minHeight = 0)
        val label: Placeable = measurables.first().measure(loose)
        val ring: Placeable? = measurables.getOrNull(1)?.measure(loose)
        val roomBesideLabel: Int = (constraints.maxWidth - label.width) / 2
        val ringRoom: Int = if (ring == null) 0 else ring.width + gap.roundToPx()
        val isRingBeside: Boolean = ringRoom <= roomBesideLabel

        return layout(label.width, label.height) {
            label.placeWithLayer(0, 0) { alpha = if (isRingBeside) 1f else 0f }
            if (ring != null) {
                val ringLeft: Int = if (isRingBeside) -ringRoom else (label.width - ring.width) / 2
                ring.place(ringLeft, (label.height - ring.height) / 2)
            }
        }
    }
}
