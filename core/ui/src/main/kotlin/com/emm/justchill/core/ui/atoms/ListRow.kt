package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.presentation.category.CategoryIcon
import com.emm.justchill.core.ui.category.icon
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

private val RowHeight: Dp = 60.dp

private const val TEXT_MAX_LINES: Int = 2

@Composable
fun ListRow(
    title: String,
    end: RowEnd,
    lead: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    titleDetail: String? = null,
    secondLine: String? = null,
    action: LabeledAction? = null,
    under: (@Composable () -> Unit)? = null,
) {
    require(action != null || end is RowEnd.Amount) { "A chevron says that the row opens something" }
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val amount: RowEnd.Amount? = end as? RowEnd.Amount

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.s3),
        modifier = modifier
            .fillMaxWidth()
            .then(if (action == null) Modifier.semantics(mergeDescendants = true) {} else Modifier.opens(action))
            .heightIn(min = RowHeight)
            .padding(horizontal = spacing.s5, vertical = spacing.s2),
    ) {
        lead()
        Column(modifier = Modifier.weight(1f)) {
            Layout(
                content = {
                    RowText(title = title, titleDetail = titleDetail, secondLine = secondLine)
                    if (amount != null) RowAmount(amount)
                },
                measurePolicy = TextBesideAmountPolicy(gap = spacing.s3),
            )
            under?.invoke()
        }
        if (end is RowEnd.Chevron) ChevronTrailing()
    }
}

@Composable
private fun Modifier.opens(action: LabeledAction): Modifier {
    val colors: EmmColors = LocalEmmColors.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isPressed: Boolean by interactionSource.collectIsPressedAsState()
    val isFocused: Boolean by interactionSource.collectIsFocusedAsState()

    return background(if (isPressed) colors.surface1 else Color.Transparent)
        .border(
            width = FocusRingStroke,
            color = if (isFocused) colors.accentInk else Color.Transparent,
            shape = LocalEmmRadii.current.rTile,
        )
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClickLabel = action.label,
            role = Role.Button,
            onClick = action.onClick,
        )
}

@Composable
private fun RowText(title: String, titleDetail: String?, secondLine: String?) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current
    val titleWithDetail: AnnotatedString = buildAnnotatedString {
        append(title)
        if (titleDetail != null) {
            append(" ")
            withStyle(type.bodyM.toSpanStyle().copy(color = colors.textSecondary)) { append(titleDetail) }
        }
    }

    Column {
        Text(
            text = titleWithDetail,
            style = type.titleM,
            color = colors.textPrimary,
            maxLines = TEXT_MAX_LINES,
            overflow = TextOverflow.Ellipsis,
        )
        if (secondLine != null) {
            Text(
                text = secondLine,
                style = type.bodyM,
                color = colors.textSecondary,
                maxLines = TEXT_MAX_LINES,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun RowAmount(amount: RowEnd.Amount) {
    val hasOtherWords: Boolean = amount.spokenText != amount.text

    Text(
        text = amount.text,
        style = LocalEmmType.current.amountM,
        color = amount.tone.color(LocalEmmColors.current),
        maxLines = 1,
        softWrap = false,
        modifier = Modifier.semantics { if (hasOtherWords) contentDescription = amount.spokenText },
    )
}

@PreviewAtom
@Composable
private fun ListRowPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            ListRow(
                title = "Almuerzo",
                secondLine = "Comida · Yape",
                end = RowEnd.Amount("S/\u00A018.00"),
                lead = { CategoryTile(icon = CategoryIcon.Food.icon, colorId = "orange") },
                action = LabeledAction(label = "Ver el movimiento", onClick = {}),
            )
            ListRow(
                title = "Supermercado",
                titleDetail = "32\u00A0%",
                end = RowEnd.Amount("S/\u00A09,999,999.99"),
                lead = { CategoryTile(icon = CategoryIcon.Groceries.icon, colorId = "green") },
            )
            ListRow(
                title = "Límite del mes",
                secondLine = "S/\u00A01,800",
                end = RowEnd.Chevron,
                lead = { IconPlate(icon = Icons.Rounded.Speed) },
                action = LabeledAction(label = "Cambiar el límite", onClick = {}),
            )
            ListRow(
                title = "Ana Torres",
                secondLine = "Desde el 22 de noviembre",
                end = RowEnd.Amount("S/\u00A0245.00"),
                lead = { PersonTile(name = "Ana Torres") },
                action = LabeledAction(label = "Ver sus deudas", onClick = {}),
            )
        }
    }
}
