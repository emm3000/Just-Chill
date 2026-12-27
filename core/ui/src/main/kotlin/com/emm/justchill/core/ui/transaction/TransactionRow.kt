package com.emm.justchill.core.ui.transaction

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.transaction.TransactionUi
import com.emm.justchill.core.ui.atoms.CategoryTag
import com.emm.justchill.core.ui.atoms.pressableRow
import com.emm.justchill.core.ui.category.resolvedHue
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month

private const val WITHOUT_NOTE: String = "Sin nota"

@Composable
fun TransactionRow(
    tx: TransactionUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCategoryShown: Boolean = true,
) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val type: EmmType = LocalEmmType.current
    val amountColor: Color = if (tx.type == TransactionType.Income) colors.success else colors.textPrimary
    val spokenSummary: String = tx.spokenSummary

    OneLine(
        gap = spacing.s3,
        shortestTag = spacing.s12,
        amount = { Text(text = tx.amount, style = type.amountM, color = amountColor, maxLines = 1) },
        tag = {
            if (isCategoryShown) CategoryTag(name = tx.categoryName, hue = colors.resolvedHue(tx.categoryColorId))
        },
        note = {
            when {
                !tx.categoryLeads -> Text(
                    text = tx.description,
                    style = type.bodyM.copy(fontWeight = FontWeight.W500),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                !isCategoryShown -> Text(
                    text = WITHOUT_NOTE,
                    style = type.bodyM,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        modifier = modifier
            .fillMaxWidth()
            .pressableRow(onClickLabel = null, onClick = onClick)
            .semantics { contentDescription = spokenSummary }
            .heightIn(min = spacing.s12)
            .padding(horizontal = spacing.s6, vertical = spacing.s2),
    )
}

@Composable
private fun OneLine(
    gap: Dp,
    shortestTag: Dp,
    amount: @Composable () -> Unit,
    tag: @Composable () -> Unit,
    note: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(
        contents = listOf(amount, tag, note),
        modifier = modifier,
        measurePolicy = { (amounts: List<Measurable>, tags: List<Measurable>, notes: List<Measurable>), constraints ->
            measureOneLine(amounts.first(), tags.firstOrNull(), notes.firstOrNull(), constraints, gap, shortestTag)
        },
    )
}

private fun MeasureScope.measureOneLine(
    amount: Measurable,
    tag: Measurable?,
    note: Measurable?,
    constraints: Constraints,
    gap: Dp,
    shortestTag: Dp,
): MeasureResult {
    val gapWidth: Int = gap.roundToPx()
    val loose: Constraints = constraints.copy(minWidth = 0, minHeight = 0)
    val amountPlaceable: Placeable = amount.measure(loose)
    val amountStart: Int = constraints.maxWidth - amountPlaceable.width
    val besideAmount: Int = (amountStart - gapWidth).coerceAtLeast(0)
    val besideTag: Int = (besideAmount - gapWidth).coerceAtLeast(0)
    val tagWidth: Int = when {
        tag == null -> 0

        note == null -> besideAmount

        else -> tagWidthBesideNote(
            available = besideTag,
            noteWidth = note.maxIntrinsicWidth(Constraints.Infinity),
            tagWidth = tag.maxIntrinsicWidth(Constraints.Infinity),
            shortestTag = shortestTag.roundToPx(),
        )
    }
    val tagPlaceable: Placeable? = tag?.takeIf { tagWidth > 0 }?.measure(loose.copy(maxWidth = tagWidth))
    val noteWidth: Int = if (tagPlaceable == null) besideAmount else (besideTag - tagPlaceable.width).coerceAtLeast(0)
    val notePlaceable: Placeable? = note?.measure(loose.copy(maxWidth = noteWidth))
    val tagStart: Int = if (note == null) 0 else besideAmount - (tagPlaceable?.width ?: 0)
    val height: Int = listOfNotNull(amountPlaceable, tagPlaceable, notePlaceable)
        .maxOf(Placeable::height)
        .coerceAtLeast(constraints.minHeight)

    return layout(constraints.maxWidth, height) {
        notePlaceable?.placeRelative(0, (height - notePlaceable.height) / 2)
        tagPlaceable?.placeRelative(tagStart, (height - tagPlaceable.height) / 2)
        amountPlaceable.placeRelative(amountStart, (height - amountPlaceable.height) / 2)
    }
}

internal fun tagWidthBesideNote(available: Int, noteWidth: Int, tagWidth: Int, shortestTag: Int): Int {
    val roomForTag: Int = maxOf(available / 2, available - noteWidth)
    val fittedTag: Int = minOf(tagWidth, roomForTag)
    val isReadable: Boolean = fittedTag >= minOf(tagWidth, shortestTag)
    return if (isReadable) fittedTag else 0
}

@PreviewAtom
@Composable
private fun TransactionRowPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            previewRows.forEach { tx: TransactionUi -> TransactionRow(tx = tx, onClick = {}) }
            previewRows.forEach { tx: TransactionUi -> TransactionRow(tx = tx, onClick = {}, isCategoryShown = false) }
        }
    }
}

private val previewSpend: TransactionUi = TransactionUi(
    transactionId = "market",
    type = TransactionType.Spend,
    amount = "−S/ 48.20",
    description = "Pollo y verduras",
    occurredAt = LocalDateTime(year = 2026, month = Month.DECEMBER, day = 25, hour = 13, minute = 0),
    categoryName = "Comida",
    categoryColorId = "red",
)

private val previewRows: List<TransactionUi> = listOf(
    previewSpend,
    previewSpend.copy(
        type = TransactionType.Income,
        amount = "+S/ 700.00",
        description = "Página web",
        categoryName = "Freelance",
        categoryColorId = "green",
    ),
    previewSpend.copy(description = "", categoryName = "Transporte", categoryColorId = "orange"),
    previewSpend.copy(
        amount = "−S/ 1,234,567.00",
        description = "Cuota inicial del departamento de mis padres",
        categoryName = "Cuidado personal, salud y seguros",
        categoryColorId = "blue",
    ),
)
