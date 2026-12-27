package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    level: SectionLevel = SectionLevel.Page,
    amount: String? = null,
    amountTone: AmountTone = AmountTone.Mute,
    column: Dp = LocalEmmSpacing.current.s4,
) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val type: EmmType = LocalEmmType.current
    val titleStyle: TextStyle = when (level) {
        SectionLevel.Page -> type.titleL
        SectionLevel.Group -> type.titleM
    }
    val amountStyle: TextStyle = when (level) {
        SectionLevel.Page -> type.amountM
        SectionLevel.Group -> type.amountS
    }

    FlowRow(
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { heading() }
            .padding(horizontal = column, vertical = spacing.s2),
    ) {
        Text(
            text = title,
            style = titleStyle,
            color = colors.textPrimary,
            modifier = Modifier.padding(end = spacing.s3),
        )
        if (amount != null) {
            Text(text = amount, style = amountStyle, color = amountTone.color(colors))
        }
    }
}

@PreviewAtom
@Composable
private fun SectionHeaderPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            SectionHeader(title = "Por categoría")
            SectionHeader(title = "Neto de diciembre", amount = "+S/ 1,915.50", amountTone = AmountTone.Pos)
            SectionHeader(title = "Hoy, viernes 25", level = SectionLevel.Group, amount = "S/ 62.20")
        }
    }
}
