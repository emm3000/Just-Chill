package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.edgeGiveback

@Composable
fun ControlHeader(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    exit: HeaderExit = HeaderExit.Back,
    control: @Composable () -> Unit,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val start: Dp = spacing.s5 - spacing.edgeGiveback(spacing.s6)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().padding(start = start, top = spacing.s2, end = spacing.s5),
    ) {
        ExitButton(exit = exit, onClick = onBack)
        Box(contentAlignment = Alignment.CenterEnd, modifier = Modifier.weight(1f)) { control() }
    }
}

@PreviewAtom
@Composable
private fun ControlHeaderPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            ControlHeader(onBack = {}, exit = HeaderExit.Close) {
                TwoWayControl(first = "Gasto", second = "Ingreso", selected = "Gasto", onSelect = {}, label = { it })
            }
        }
    }
}
