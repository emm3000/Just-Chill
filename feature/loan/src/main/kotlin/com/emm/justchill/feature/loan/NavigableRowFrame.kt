package com.emm.justchill.feature.loan

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.emm.justchill.core.ui.atoms.ChevronTrailing
import com.emm.justchill.core.ui.atoms.Hairline
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun NavigableRowFrame(onClickLabel: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isPressed: Boolean by interactionSource.collectIsPressedAsState()
    val ground: Color = if (isPressed) colors.surface1 else Color.Transparent

    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.s3),
            modifier = Modifier
                .fillMaxWidth()
                .background(ground)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClickLabel = onClickLabel,
                    onClick = onClick,
                )
                .heightIn(min = spacing.s12)
                .padding(horizontal = spacing.s4, vertical = spacing.s3),
        ) {
            Box(modifier = Modifier.weight(1f)) { content() }
            ChevronTrailing()
        }
        Hairline()
    }
}

@PreviewAtom
@Composable
private fun NavigableRowFramePreview() {
    EmmTheme {
        Box(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            NavigableRowFrame(onClickLabel = "Ver", onClick = {}) {
                Text(
                    text = "María",
                    style = LocalEmmType.current.titleM,
                    color = LocalEmmColors.current.textPrimary,
                )
            }
        }
    }
}
