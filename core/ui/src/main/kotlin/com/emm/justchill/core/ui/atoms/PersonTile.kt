package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.presentation.loan.personInitial
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
fun PersonTile(name: String, modifier: Modifier = Modifier, isSettled: Boolean = false) {
    val colors: EmmColors = LocalEmmColors.current

    Tile(ground = colors.surface2, shape = LocalEmmRadii.current.rFull, modifier = modifier) {
        Text(
            text = personInitial(name),
            style = LocalEmmType.current.amountM,
            color = if (isSettled) colors.textSecondary else colors.textPrimary,
            maxLines = 1,
        )
    }
}

@PreviewAtom
@Composable
private fun PersonTilePreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5)) {
            PersonTile(name = "Ana Torres")
            PersonTile(name = "Juan", isSettled = true)
        }
    }
}
