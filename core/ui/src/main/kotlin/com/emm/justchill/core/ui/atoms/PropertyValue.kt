package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
fun PropertyValue(text: String, modifier: Modifier = Modifier, tone: AmountTone = AmountTone.Neutral) {
    Text(
        text = text,
        style = LocalEmmType.current.amountM,
        color = tone.color(LocalEmmColors.current),
        modifier = modifier,
    )
}

@PreviewAtom
@Composable
private fun PropertyValuePreview() {
    EmmTheme {
        Column(
            modifier = Modifier
                .background(LocalEmmColors.current.bg)
                .padding(LocalEmmSpacing.current.s4),
        ) {
            PropertyValue(text = "S/ 1,284.50")
            PropertyValue(text = "+S/ 1,915.50", tone = AmountTone.Pos)
            PropertyValue(text = "Elige una cuenta", tone = AmountTone.Mute)
        }
    }
}
