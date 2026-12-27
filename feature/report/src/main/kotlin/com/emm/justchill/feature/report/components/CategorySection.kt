package com.emm.justchill.feature.report.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.CategoryTag
import com.emm.justchill.core.ui.atoms.SectionHeader
import com.emm.justchill.core.ui.category.resolvedHue
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.report.CategoryShare

@Composable
fun CategorySection(shares: List<CategoryShare>, modifier: Modifier = Modifier) {
    val countText: String = if (shares.size == 1) "1 categoría" else "${shares.size} categorías"

    Column(modifier = modifier.fillMaxWidth()) {
        SectionHeader(title = "Por categoría", amount = countText)
        BarRows(
            rows = shares.toBarRowItems(),
            modifier = Modifier.padding(horizontal = LocalEmmSpacing.current.s4),
        )
    }
}

internal fun List<CategoryShare>.toBarRowItems(): List<BarRowItem> = map { share ->
    BarRowItem(
        spokenText = share.spokenSummary,
        fraction = share.fraction,
        amountText = share.amountFormatted,
        percentText = "${share.percentage}%",
        name = { CategoryTag(name = share.name, hue = LocalEmmColors.current.resolvedHue(share.colorKey)) },
    )
}

@PreviewAtom
@Composable
private fun CategorySectionPreview() {
    EmmTheme {
        CategorySection(
            shares = listOf(
                CategoryShare("1", "Sueldo", "S/\u00A04,500", percentage = 73, colorKey = "blue"),
                CategoryShare(
                    "2",
                    "Cuidado personal y salud",
                    "S/\u00A01,234,567",
                    percentage = 19,
                    colorKey = "green",
                ),
                CategoryShare(null, "Sin categoría", "S/\u00A0400", percentage = 6, colorKey = null),
            ),
            modifier = Modifier.background(LocalEmmColors.current.bg),
        )
    }
}
