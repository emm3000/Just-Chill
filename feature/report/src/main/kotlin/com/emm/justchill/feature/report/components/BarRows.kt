package com.emm.justchill.feature.report.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import com.emm.justchill.core.ui.atoms.CategoryTag
import com.emm.justchill.core.ui.atoms.Hairline
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun BarRows(rows: List<BarRowItem>, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Layout(
        contents = listOf(
            { rows.forEach { row -> SpokenGround(row.spokenText) } },
            { rows.forEach { row -> Unspoken { row.name() } } },
            { rows.forEachIndexed { index, row -> Unspoken { HorizontalBar(row = row, index = index) } } },
            {
                rows.forEach { row ->
                    Unspoken {
                        Figure(
                            row.percentText.orEmpty(),
                            type.amountS,
                            colors.textSecondary,
                        )
                    }
                }
            },
            { rows.forEach { row -> Unspoken { Figure(row.amountText, type.amountM, colors.textPrimary) } } },
        ),
        modifier = modifier.fillMaxWidth(),
        measurePolicy = { slots: List<List<Measurable>>, constraints: Constraints ->
            measureBarRows(slots = slots, width = constraints.maxWidth, spacing = spacing)
        },
    )
}

@Composable
private fun SpokenGround(spokenText: String) {
    Box(
        contentAlignment = Alignment.TopStart,
        modifier = Modifier.semantics { contentDescription = spokenText },
    ) {
        Hairline()
    }
}

@Composable
private fun Unspoken(content: @Composable () -> Unit) {
    Box(modifier = Modifier.clearAndSetSemantics {}) { content() }
}

@Composable
private fun Figure(text: String, style: TextStyle, color: Color) {
    Text(text = text, style = style, color = color)
}

@Composable
private fun HorizontalBar(row: BarRowItem, index: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth(animatedBarFraction(target = row.fraction, index = index))
            .height(LocalEmmSpacing.current.s2)
            .background(
                color = LocalEmmColors.current.chartBar(row.isCurrentMonth),
                shape = LocalEmmRadii.current.rXS,
            ),
    )
}

@PreviewAtom
@Composable
private fun BarRowsPreview() {
    EmmTheme {
        val colors: EmmColors = LocalEmmColors.current
        BarRows(
            rows = listOf(
                BarRowItem(
                    spokenText = "Comida: S/\u00A01,840, 60 por ciento del total",
                    fraction = 0.6f,
                    amountText = "S/\u00A01,840",
                    percentText = "60%",
                    name = { CategoryTag(name = "Comida", hue = colors.terracotta) },
                ),
                BarRowItem(
                    spokenText = "Transporte: S/\u00A0920, 30 por ciento del total",
                    fraction = 0.3f,
                    amountText = "S/\u00A0920",
                    percentText = "30%",
                    name = { CategoryTag(name = "Transporte", hue = colors.ochre) },
                ),
            ),
            modifier = Modifier
                .background(colors.bg)
                .padding(LocalEmmSpacing.current.s4),
        )
    }
}
