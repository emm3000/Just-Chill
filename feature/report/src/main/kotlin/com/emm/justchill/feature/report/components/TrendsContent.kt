package com.emm.justchill.feature.report.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.report.TrendsUiData

@Composable
fun TrendsContent(trends: TrendsUiData, modifier: Modifier = Modifier) {
    when {
        !trends.isLoaded -> Unit
        trends.isEarlyState -> TrendsEarlyState(modifier = modifier)
        else -> LoadedTrends(trends = trends, modifier = modifier)
    }
}

@Composable
private fun LoadedTrends(trends: TrendsUiData, modifier: Modifier = Modifier) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.s6),
    ) {
        SavingsRateSection(trends = trends)

        IncomeVsSpendSection(
            items = trends.monthlyBars,
            averageIncomeFormatted = trends.averageIncomeFormatted,
            averageExpenseFormatted = trends.averageExpenseFormatted,
        )

        if (trends.topExpenses.isNotEmpty()) {
            TopExpensesSection(items = trends.topExpenses)
        }
    }
}

@Composable
private fun TrendsEarlyState(modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.s4, vertical = spacing.s12),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.s3),
    ) {
        Icon(
            imageVector = Icons.Outlined.TrendingUp,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(spacing.s12),
        )
        Spacer(Modifier.height(spacing.s2))
        Text(
            text = "Vuelve cuando tengas más historial",
            style = type.headlineM,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "Tendencias necesita al menos 3 meses para tener algo útil que mostrar.",
            style = type.bodyM,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview
@Composable
private fun TrendsEarlyStatePreview() {
    EmmTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(LocalEmmColors.current.bg),
        ) {
            TrendsContent(trends = TrendsUiData(isLoaded = true, isEarlyState = true))
        }
    }
}
