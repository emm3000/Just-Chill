package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
fun Block(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = modifier.blockGround(LocalEmmColors.current.surface1), content = content)
}

@Composable
internal fun Modifier.blockGround(color: Color): Modifier = fillMaxWidth()
    .background(color = color, shape = LocalEmmRadii.current.rBlock)
    .padding(LocalEmmSpacing.current.s4)

@PreviewAtom
@Composable
private fun BlockPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5)) {
            Block {
                Text(
                    text = "De cada S/\u00A0100 que entraron, gastaste S/\u00A050 y te quedaron S/\u00A050.",
                    style = LocalEmmType.current.bodyL,
                    color = LocalEmmColors.current.textPrimary,
                )
            }
        }
    }
}
