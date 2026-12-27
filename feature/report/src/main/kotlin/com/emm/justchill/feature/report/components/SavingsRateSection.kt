package com.emm.justchill.feature.report.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.PropertyBlock
import com.emm.justchill.core.ui.atoms.PropertyRow
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.report.TRENDS_WINDOW_MONTHS
import com.emm.justchill.feature.report.TrendsUiData
import com.emm.justchill.feature.report.formatRatePercent

@Composable
fun SavingsRateSection(trends: TrendsUiData, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val deltaText: String? = trends.deltaText
    val deltaDescription: String? = trends.deltaDescription

    Column(modifier = modifier.fillMaxWidth()) {
        PropertyBlock {
            PropertyRow(icon = Icons.Outlined.Savings, label = "Tasa de ahorro") {
                Text(
                    text = formatRatePercent(trends.savingsRatePercent),
                    style = type.amountM,
                    color = if (trends.isSavingsRateDeficit) colors.danger else colors.textPrimary,
                )
            }
            if (deltaText != null && deltaDescription != null) {
                PropertyRow(
                    icon = Icons.AutoMirrored.Outlined.CompareArrows,
                    label = "vs $TRENDS_WINDOW_MONTHS meses previos",
                ) {
                    ComparisonValue(
                        text = deltaText,
                        description = deltaDescription,
                        directionUp = trends.deltaIsPositive,
                        isPositive = trends.deltaIsPositive,
                    )
                }
            }
        }
        if (trends.contextSentence.isNotBlank()) {
            Text(
                text = trends.contextSentence,
                style = type.bodyM,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = spacing.s4, vertical = spacing.s2),
            )
        }
    }
}

@PreviewAtom
@Composable
private fun SavingsRateSectionPreview() {
    EmmTheme {
        SavingsRateSection(
            trends = TrendsUiData(
                savingsRatePercent = 26,
                deltaText = "4 pts",
                deltaIsPositive = true,
                contextSentence = "Ahorraste el 26% de lo que entró, 4 puntos más que en los 6 meses previos.",
            ),
            modifier = Modifier.background(LocalEmmColors.current.bg),
        )
    }
}
