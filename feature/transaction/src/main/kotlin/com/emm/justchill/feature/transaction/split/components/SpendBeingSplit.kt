package com.emm.justchill.feature.transaction.split.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.transaction.MovementFigure
import com.emm.justchill.feature.transaction.split.SplitSpendPage
import com.emm.justchill.feature.transaction.split.amongWhom
import com.emm.justchill.feature.transaction.split.populatedSplitPage

@Composable
internal fun SpendBeingSplit(page: SplitSpendPage.Splitting, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current

    Column(modifier = modifier) {
        Text(text = page.split.loanNote, style = type.titleM, color = colors.textPrimary)
        MovementFigure(amount = page.spend.amount, type = page.spend.type)
        Text(text = page.amongWhom, style = type.bodyL, color = colors.textSecondary)
    }
}

@PreviewAtom
@Composable
private fun SpendBeingSplitPreview() {
    EmmTheme { SpendBeingSplit(page = populatedSplitPage()) }
}
