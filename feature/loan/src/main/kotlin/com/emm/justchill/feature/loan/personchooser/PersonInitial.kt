package com.emm.justchill.feature.loan.personchooser

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.presentation.loan.personInitial
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

internal val chipInitialSize: Dp
    @Composable get() = LocalEmmSpacing.current.s8

@Composable
internal fun PersonInitial(name: String, isMuted: Boolean, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(chipInitialSize)
            .background(color = colors.surface2, shape = LocalEmmRadii.current.rFull)
            .clearAndSetSemantics {},
    ) {
        Text(
            text = personInitial(name),
            style = LocalEmmType.current.labelL,
            color = if (isMuted) colors.textSecondary else colors.textPrimary,
            maxLines = 1,
        )
    }
}

@PreviewAtom
@Composable
private fun PersonInitialPreview() {
    EmmTheme {
        PersonInitial(name = "Ana Torres", isMuted = false)
    }
}
