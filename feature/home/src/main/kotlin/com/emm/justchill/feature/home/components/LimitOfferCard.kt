package com.emm.justchill.feature.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.ui.atoms.Block
import com.emm.justchill.core.ui.atoms.MainButton
import com.emm.justchill.core.ui.atoms.MainButtonGround
import com.emm.justchill.core.ui.atoms.QuietButton
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun LimitOfferCard(onSetLimit: () -> Unit, onDecline: () -> Unit, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val type: EmmType = LocalEmmType.current

    Block(modifier = modifier) {
        Text(
            text = "¿Quieres saber cuánto te queda?",
            style = type.titleL,
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = "Ponle un límite al mes. No bloquea nada ni te manda avisos.",
            style = type.bodyL,
            color = colors.textSecondary,
            modifier = Modifier.padding(top = spacing.s1, bottom = spacing.s3),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.s2),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            MainButton(
                label = "Poner un límite",
                onClick = onSetLimit,
                ground = MainButtonGround.TextPrimary,
                modifier = Modifier.width(IntrinsicSize.Max),
            )
            QuietButton(label = "Ahora no", onClick = onDecline)
        }
    }
}
