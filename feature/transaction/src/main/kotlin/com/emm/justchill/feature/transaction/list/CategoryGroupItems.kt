package com.emm.justchill.feature.transaction.list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.ui.atoms.CategoryTag
import com.emm.justchill.core.ui.atoms.ChevronTrailing
import com.emm.justchill.core.ui.atoms.SectionHeader
import com.emm.justchill.core.ui.atoms.SectionLevel
import com.emm.justchill.core.ui.category.resolvedHue
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

internal fun LazyListScope.categoryGroupItems(categories: List<CategoryGroup>, onOpen: (CategoryGroupKey) -> Unit) {
    categories.groupBy { group -> group.key.type }.forEach { (type: TransactionType, groups: List<CategoryGroup>) ->
        item(key = "type-$type", contentType = "type-header") {
            SectionHeader(
                title = type.pluralName,
                level = SectionLevel.Group,
                column = LocalEmmSpacing.current.s6,
                modifier = Modifier.padding(top = LocalEmmSpacing.current.s2),
            )
        }
        items(
            items = groups,
            key = { group: CategoryGroup -> "category-$type-${group.key.categoryId?.value}" },
            contentType = { "category" },
        ) { group: CategoryGroup ->
            CategoryGroupRow(group = group, onClick = { onOpen(group.key) })
        }
    }
}

@Composable
private fun CategoryGroupRow(group: CategoryGroup, onClick: () -> Unit) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isPressed: Boolean by interactionSource.collectIsPressedAsState()
    val ground: Color = if (isPressed) colors.surface1 else Color.Transparent
    val amountColor: Color = if (group.key.type == TransactionType.Income) colors.success else colors.textPrimary
    val spokenSummary: String = group.spokenSummary

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.s2),
        modifier = Modifier
            .fillMaxWidth()
            .background(ground)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClickLabel = "Ver movimientos",
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = spokenSummary }
            .heightIn(min = spacing.s12)
            .padding(start = spacing.s6, end = spacing.s6, top = spacing.s2, bottom = spacing.s2),
    ) {
        FlowRow(
            verticalArrangement = Arrangement.spacedBy(spacing.s1),
            itemVerticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            CategoryTag(
                name = group.name,
                hue = colors.resolvedHue(group.colorId),
                modifier = Modifier.padding(end = spacing.s3),
            )
            Text(
                text = group.signedSubtotal,
                style = LocalEmmType.current.amountM,
                color = amountColor,
                textAlign = TextAlign.End,
                softWrap = false,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
        }
        ChevronTrailing()
    }
}

private val TransactionType.pluralName: String
    get() = when (this) {
        TransactionType.Income -> "Ingresos"
        TransactionType.Spend -> "Gastos"
    }

@PreviewAtom
@Composable
private fun CategoryGroupRowPreview() {
    val food = CategoryGroup(
        key = CategoryGroupKey(TransactionType.Spend, CategoryId("food")),
        name = "Comida",
        colorId = "red",
        subtotal = Money(48_210L),
        days = emptyList(),
    )
    val insurance: CategoryGroup = food.copy(name = "Cuidado personal, salud y seguros", subtotal = Money(123_456_700L))
    val salary: CategoryGroup = food.copy(
        key = CategoryGroupKey(TransactionType.Income, CategoryId("salary")),
        name = "Sueldo",
        colorId = "green",
    )
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            listOf(food, insurance, salary).forEach { group: CategoryGroup ->
                CategoryGroupRow(group = group, onClick = {})
            }
        }
    }
}
