package com.emm.justchill.feature.report.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.ui.atoms.CategoryTag
import com.emm.justchill.core.ui.atoms.Hairline
import com.emm.justchill.core.ui.atoms.SectionHeader
import com.emm.justchill.core.ui.category.resolvedHue
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.report.TRENDS_WINDOW_MONTHS
import com.emm.justchill.feature.report.TopCategoryItem

@Composable
fun TopExpensesSection(items: List<TopCategoryItem>, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        SectionHeader(title = "Tus mayores gastos", amount = "Total de $TRENDS_WINDOW_MONTHS meses")
        items.forEach { item ->
            Hairline(modifier = Modifier.padding(horizontal = LocalEmmSpacing.current.s4))
            TopExpenseRow(item = item)
        }
    }
}

@Composable
private fun TopExpenseRow(item: TopCategoryItem) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing.s3),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = spacing.s4, vertical = spacing.s3),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.s1), modifier = Modifier.weight(1f)) {
            CategoryTag(name = item.name, hue = colors.resolvedHue(item.colorKey))
            Text(text = item.topMetaText, style = type.bodyM, color = colors.textSecondary)
        }
        Text(text = item.totalFormatted, style = type.amountM, color = colors.textPrimary)
    }
}

@PreviewAtom
@Composable
private fun TopExpensesSectionPreview() {
    EmmTheme {
        TopExpensesSection(
            items = listOf(
                TopCategoryItem("1", "Comida", "red", "S/\u00A01,840", "Top en 4 de 6 meses"),
                TopCategoryItem("2", "Transporte", "orange", "S/\u00A0960", "Top en 3 de 6 meses"),
                TopCategoryItem("3", "Cuidado personal y salud", "blue", "S/\u00A01,234,567", "Top en 6 de 6 meses"),
            ),
            modifier = Modifier.background(LocalEmmColors.current.bg),
        )
    }
}
