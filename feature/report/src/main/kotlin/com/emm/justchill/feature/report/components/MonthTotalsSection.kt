package com.emm.justchill.feature.report.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.atoms.PropertyBlock
import com.emm.justchill.core.ui.atoms.PropertyRow
import com.emm.justchill.core.ui.atoms.PropertyValue
import com.emm.justchill.core.ui.atoms.SectionHeader
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.feature.report.ReportUiState
import kotlinx.datetime.Month

@Composable
fun MonthTotalsSection(state: ReportUiState, modifier: Modifier = Modifier) {
    val totalLabel: String = when (state.selectedType) {
        TransactionType.Income -> "Total ingresos"
        TransactionType.Spend -> "Total gastos"
    }
    val totalTone: AmountTone = when (state.selectedType) {
        TransactionType.Income -> AmountTone.Pos
        TransactionType.Spend -> AmountTone.Neutral
    }
    val comparisonLabel: String? = state.comparisonText
    val comparisonText: String? = state.comparisonValueText
    val comparisonDescription: String? = state.comparisonValueDescription

    Column(modifier = modifier.fillMaxWidth()) {
        SectionHeader(title = "Resumen")
        PropertyBlock {
            PropertyRow(icon = Icons.Outlined.Payments, label = totalLabel) {
                PropertyValue(text = state.totalFormatted, tone = totalTone)
            }
            if (comparisonLabel != null && comparisonText != null && comparisonDescription != null) {
                PropertyRow(icon = Icons.AutoMirrored.Outlined.CompareArrows, label = comparisonLabel) {
                    ComparisonValue(
                        text = comparisonText,
                        description = comparisonDescription,
                        directionUp = state.comparisonDirectionUp,
                        isPositive = state.comparisonIsPositive,
                    )
                }
            }
            PropertyRow(icon = Icons.Outlined.Receipt, label = "Movimientos") {
                PropertyValue(text = state.movementCount.toString())
            }
            PropertyRow(icon = Icons.Outlined.Equalizer, label = "Promedio") {
                PropertyValue(text = state.averageFormatted)
            }
        }
    }
}

@PreviewAtom
@Composable
private fun MonthTotalsSectionPreview() {
    EmmTheme {
        MonthTotalsSection(
            state = ReportUiState(
                month = YearMonth(year = 2026, month = Month.DECEMBER),
                totalFormatted = "S/\u00A01,234,567.00",
                comparisonText = "vs Noviembre",
                comparisonDirectionUp = true,
                comparisonIsPositive = false,
                comparisonAmountFormatted = "S/\u00A01,233,077",
                comparisonPercent = 827,
                movementCount = 27,
                averageFormatted = "S/\u00A045,725",
            ),
            modifier = Modifier.background(LocalEmmColors.current.bg),
        )
    }
}
