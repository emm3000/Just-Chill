package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

internal const val RETRY_LABEL: String = "Reintentar"

private const val WHAT_TO_DO: String = "Prueba otra vez. Si sigue igual, cierra la app y vuelve a abrirla."

private val FailureTileSize: Dp = 56.dp

@Composable
fun FailedState(title: String, isRetrying: Boolean, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val type: EmmType = LocalEmmType.current

    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.s3),
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.s5, vertical = spacing.s6),
    ) {
        Tile(ground = colors.dangerGround, shape = LocalEmmRadii.current.rTile, size = FailureTileSize) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = colors.danger,
                modifier = Modifier.size(spacing.s8),
            )
        }
        Text(
            text = title,
            style = type.headlineL.copy(lineBreak = LineBreak.Heading),
            color = colors.textPrimary,
            modifier = Modifier.semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
        )
        Text(text = WHAT_TO_DO, style = type.bodyL, color = colors.textSecondary)
        NeutralButton(
            label = RETRY_LABEL,
            onClick = onRetry,
            state = if (isRetrying) ButtonState.Busy else ButtonState.Enabled,
            modifier = Modifier.padding(top = spacing.s1).width(IntrinsicSize.Max),
        )
    }
}

@PreviewAtom
@Composable
private fun FailedStatePreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            FailedState(title = "No pudimos leer tus deudas", isRetrying = false, onRetry = {})
        }
    }
}
