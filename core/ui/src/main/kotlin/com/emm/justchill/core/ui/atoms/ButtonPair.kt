package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
fun ButtonPair(first: @Composable () -> Unit, second: @Composable () -> Unit, modifier: Modifier = Modifier) {
    val gap: Dp = LocalEmmSpacing.current.s2

    Layout(
        content = {
            Box(propagateMinConstraints = true) { first() }
            Box(propagateMinConstraints = true) { second() }
        },
        measurePolicy = PairMeasurePolicy(gap = gap, isAlwaysFilling = true),
        modifier = modifier,
    )
}

@PreviewAtom
@Composable
private fun ButtonPairPreview() {
    EmmTheme {
        Box(modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5)) {
            ButtonPair(
                first = { MainButton(label = "Pedirle la plata", onClick = {}) },
                second = { NeutralButton(label = "Me pagó", onClick = {}) },
            )
        }
    }
}
