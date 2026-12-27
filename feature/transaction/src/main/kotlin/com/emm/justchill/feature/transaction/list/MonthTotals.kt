package com.emm.justchill.feature.transaction.list

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.format.format
import com.emm.justchill.core.presentation.format.formatNeutral
import com.emm.justchill.core.presentation.format.positiveMoneyFormatted
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.atoms.PropertyBlock
import com.emm.justchill.core.ui.atoms.PropertyRow
import com.emm.justchill.core.ui.atoms.PropertyValue
import com.emm.justchill.core.ui.theme.LocalEmmSpacing

@Composable
internal fun MonthTotals(summary: MonthSummaryUi, modifier: Modifier = Modifier) {
    val column: Dp = LocalEmmSpacing.current.s6

    PropertyBlock(modifier = modifier) {
        PropertyRow(icon = Icons.Outlined.ArrowUpward, label = "Gastado", column = column) {
            PropertyValue(text = formatNeutral(summary.spend.format()))
        }
        PropertyRow(icon = Icons.Outlined.ArrowDownward, label = "Entró", column = column) {
            PropertyValue(text = formatNeutral(summary.income.format()))
        }
        PropertyRow(icon = Icons.Outlined.DragHandle, label = "Neto", column = column) {
            PropertyValue(text = summary.net.positiveMoneyFormatted(), tone = balanceTone(summary.net))
        }
    }
}

internal fun balanceTone(net: Money): AmountTone = if (net.cents > 0L) AmountTone.Pos else AmountTone.Neutral
