package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.presentation.category.CategoryIcon
import com.emm.justchill.core.ui.category.icon
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

private val RowHeight: Dp = 60.dp

@Composable
fun ListRow(
    title: String,
    end: RowEnd,
    lead: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    titleDetail: String? = null,
    labelAbove: String? = null,
    secondLine: String? = null,
    isSecondLineWhole: Boolean = false,
    isDanger: Boolean = false,
    action: LabeledAction? = null,
    under: (@Composable () -> Unit)? = null,
) {
    require(action != null || end !is RowEnd.Chevron) { "A chevron says that the row opens something" }
    require(action != null || end !is RowEnd.Check) { "A check says that the row can be chosen" }
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val edgeGiveback: Dp = when (end) {
        is RowEnd.Controls -> end.edgeGiveback
        is RowEnd.Amount, is RowEnd.Check, RowEnd.Chevron, RowEnd.Bare -> spacing.s0
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.s3),
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (action == null) Modifier.semantics(mergeDescendants = true) {} else Modifier.pressable(action, end),
            )
            .heightIn(min = RowHeight)
            .padding(start = spacing.s5, top = spacing.s2, end = spacing.s5 - edgeGiveback, bottom = spacing.s2),
    ) {
        lead()
        Column(modifier = Modifier.weight(1f)) {
            Layout(
                content = {
                    RowText(
                        title = title,
                        titleDetail = titleDetail,
                        labelAbove = labelAbove,
                        secondLine = secondLine,
                        isSecondLineWhole = isSecondLineWhole,
                        isDanger = isDanger,
                    )
                    if (end is RowEnd.Amount) RowAmount(end)
                    if (end is RowEnd.Controls) {
                        Row(verticalAlignment = Alignment.CenterVertically, content = end.content)
                    }
                },
                measurePolicy = TextBesideAmountPolicy(gap = spacing.s3, canEndShrink = end is RowEnd.Controls),
            )
            under?.invoke()
        }
        if (end is RowEnd.Chevron) ChevronTrailing()
        if (end is RowEnd.Check) RowCheck(end)
    }
}

@Composable
private fun Modifier.pressable(action: LabeledAction, end: RowEnd): Modifier {
    val colors: EmmColors = LocalEmmColors.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isPressed: Boolean by interactionSource.collectIsPressedAsState()
    val isFocused: Boolean by interactionSource.collectIsFocusedAsState()

    return background(if (isPressed) colors.surface1 else Color.Transparent)
        .border(
            width = FocusRingStroke,
            color = if (isFocused) colors.accentInk else Color.Transparent,
            shape = LocalEmmRadii.current.rBlock,
        )
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClickLabel = action.label,
            role = end.role(),
            onClick = action.onClick,
        )
        .semantics { if (end is RowEnd.Check) tellChoice(end) }
}

private fun RowEnd.role(): Role = when {
    this !is RowEnd.Check -> Role.Button
    canChooseSeveral -> Role.Checkbox
    else -> Role.RadioButton
}

private fun SemanticsPropertyReceiver.tellChoice(check: RowEnd.Check) {
    if (check.canChooseSeveral) toggleableState = ToggleableState(check.isSelected) else selected = check.isSelected
}

@Composable
private fun RowCheck(check: RowEnd.Check) {
    Box(modifier = Modifier.size(LocalEmmSpacing.current.s6)) {
        if (check.isSelected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = LocalEmmColors.current.textPrimary,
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
                title = "Salidas",
                labelAbove = "En qué",
                end = RowEnd.Chevron,
                lead = { CategoryTile(icon = CategoryIcon.Food.icon, colorId = "pink") },
                action = LabeledAction(label = "Cambiar en qué", onClick = {}),
            )
            ListRow(
                title = "Efectivo",
                end = RowEnd.Check(isSelected = true),
                lead = { IconPlate(icon = Icons.Rounded.Payments) },
                action = LabeledAction(label = "Elegir", onClick = {}),
            )
            ListRow(
                title = "Eliminar mi cuenta",
                secondLine = "También borra tus copias de la nube",
                isDanger = true,
                end = RowEnd.Bare,
                lead = { IconPlate(icon = Icons.Rounded.DeleteOutline, tint = LocalEmmColors.current.danger) },
                action = LabeledAction(label = "Eliminar", onClick = {}),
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
