package com.emm.justchill.feature.loan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun LeadingTotal(label: String, total: String) {
    val type: EmmType = LocalEmmType.current
    val ink: EmmColors = LocalEmmColors.current

    Column {
        Text(text = label, style = type.bodyL, color = ink.textPrimary)
        Text(
            text = total,
            style = type.amountHero,
            color = ink.textPrimary,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(
                minFontSize = type.amountM.fontSize,
                maxFontSize = type.amountHero.fontSize,
            ),
        )
    }
}

@PreviewAtom
@Composable
private fun LeadingTotalPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            LeadingTotal(label = "Te debe", total = "S/\u00A0245.00")
        }
    }
}
