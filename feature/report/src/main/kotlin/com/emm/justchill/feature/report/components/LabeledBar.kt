package com.emm.justchill.feature.report.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.atoms.color
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

private val BarHeight: Dp = 14.dp

@Composable
internal fun LabeledBar(label: String, amount: String, amountTone: AmountTone, fraction: Float, barTone: BarTone) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val type: EmmType = LocalEmmType.current

    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.s1),
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = label,
                style = type.titleM,
                color = colors.textPrimary,
                modifier = Modifier.padding(end = spacing.s3),
            )
            Text(
                text = amount,
                style = type.amountM,
                color = amountTone.color(colors),
                maxLines = 1,
                softWrap = false,
            )
        }
        if (fraction > 0f) {
            Box(Modifier.fillMaxWidth(fraction).height(BarHeight).barFill(barTone, LocalEmmRadii.current.rS))
        } else {
            Box(Modifier.fillMaxWidth().height(BarHeight).background(colors.surface2, LocalEmmRadii.current.rS))
        }
    }
}

@PreviewAtom
@Composable
private fun LabeledBarPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg).padding(LocalEmmSpacing.current.s5)) {
            LabeledBar("Entró", "+S/\u00A03,200.00", AmountTone.Pos, fraction = 1f, barTone = BarTone.Income)
            LabeledBar("Salió", "S/\u00A0800.00", AmountTone.Neutral, fraction = 0.25f, barTone = BarTone.CurrentMonth)
        }
    }
}
