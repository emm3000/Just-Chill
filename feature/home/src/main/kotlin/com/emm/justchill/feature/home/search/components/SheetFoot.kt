package com.emm.justchill.feature.home.search.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.ui.atoms.ButtonPair
import com.emm.justchill.core.ui.atoms.MainButton
import com.emm.justchill.core.ui.atoms.MainButtonGround
import com.emm.justchill.core.ui.atoms.NeutralButton
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun SheetFoot(canClear: Boolean, onClear: () -> Unit, onDone: () -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val place: Modifier = Modifier
        .fillMaxWidth()
        .padding(start = spacing.s5, top = spacing.s3, end = spacing.s5, bottom = spacing.s4)

    if (!canClear) {
        DoneButton(onDone = onDone, modifier = place)
        return
    }

    ButtonPair(
        first = {
            NeutralButton(
                label = "Quitar",
                onClick = onClear,
                modifier = Modifier.semantics { contentDescription = "Quitar el filtro" },
            )
        },
        second = { DoneButton(onDone = onDone) },
        modifier = place,
    )
}

@Composable
private fun DoneButton(onDone: () -> Unit, modifier: Modifier = Modifier) {
    MainButton(label = "Listo", onClick = onDone, ground = MainButtonGround.TextPrimary, modifier = modifier)
}
