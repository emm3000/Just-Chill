package com.emm.justchill.feature.report.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.category.AppIconCatalog
import com.emm.justchill.core.ui.atoms.CategoryTile
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.atoms.SectionTitle
import com.emm.justchill.core.ui.category.icon
import com.emm.justchill.core.ui.category.resolvedHue
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.report.CategorySpendUi
import com.emm.justchill.feature.report.ReportCopy
import com.emm.justchill.feature.report.barFraction
import com.emm.justchill.feature.report.unsignedFormatted

@Composable
internal fun CategorySpends(categories: List<CategorySpendUi>) {
    val largest: Money = categories.firstOrNull()?.spend ?: return

    SectionTitle(ReportCopy.CATEGORIES)
    categories.forEach { category: CategorySpendUi ->
        ListRow(
            title = category.name,
            titleDetail = category.percentText,
            end = RowEnd.Amount(category.spend.unsignedFormatted()),
            lead = { CategoryTile(icon = category.icon, colorId = category.colorId) },
            under = {
                ShareBar(
                    fraction = barFraction(category.spend, largest),
                    ink = LocalEmmColors.current.resolvedHue(category.colorId).ink,
                )
            },
        )
    }
}

private val CategorySpendUi.icon: ImageVector
    get() = iconId?.let { id: String -> AppIconCatalog.findById(id).icon } ?: Icons.Rounded.Category

@Composable
private fun ShareBar(fraction: Float, ink: Color) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val shape: Shape = LocalEmmRadii.current.rXS

    Box(
        modifier = Modifier
            .padding(top = spacing.s1)
            .fillMaxWidth()
            .height(spacing.s2)
            .background(LocalEmmColors.current.surface2, shape),
    ) {
        Box(modifier = Modifier.fillMaxWidth(fraction).fillMaxHeight().background(ink, shape))
    }
}
