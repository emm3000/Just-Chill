package com.emm.justchill.feature.transaction.list

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.VerticalAlignBottom
import androidx.compose.material.icons.outlined.VerticalAlignTop
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.category.AppIconCatalog
import com.emm.justchill.core.presentation.category.CategoryIcon
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.core.ui.atoms.AmountTone
import com.emm.justchill.core.ui.atoms.CategoryTag
import com.emm.justchill.core.ui.atoms.CtaHeight
import com.emm.justchill.core.ui.atoms.IconTile
import com.emm.justchill.core.ui.atoms.IconTileSize
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.OutlinedCta
import com.emm.justchill.core.ui.atoms.PropertyBlock
import com.emm.justchill.core.ui.atoms.PropertyRow
import com.emm.justchill.core.ui.atoms.PropertyValue
import com.emm.justchill.core.ui.atoms.SearchField
import com.emm.justchill.core.ui.atoms.SectionHeader
import com.emm.justchill.core.ui.atoms.SectionLevel
import com.emm.justchill.core.ui.atoms.SegmentOption
import com.emm.justchill.core.ui.atoms.Segmented
import com.emm.justchill.core.ui.atoms.SheetDragHandle
import com.emm.justchill.core.ui.category.icon
import com.emm.justchill.core.ui.category.resolvedHue
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

private const val SHEET_HEIGHT_FRACTION: Float = 0.8f

@Suppress("LongParameterList")
@Composable
internal fun CategoryFilterSheet(
    items: List<CategorySheetItem>,
    categoriesState: FilterCategoriesState,
    incomeCount: Int,
    spendCount: Int,
    hasActiveFilter: Boolean,
    initialSegment: CategoryType,
    minAmount: Money?,
    maxAmount: Money?,
    search: (CategoryType, String) -> List<CategorySheetItem>,
    onSelect: (String) -> Unit,
    onClear: () -> Unit,
    onAmountBoundClick: (AmountRangeTarget) -> Unit,
    onAmountBoundClear: (AmountRangeTarget) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val type: EmmType = LocalEmmType.current
    val sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var segment by rememberSaveable { mutableStateOf(initialSegment) }
    var query by rememberSaveable { mutableStateOf("") }

    val totalCount: Int = items.size
    val isReady: Boolean = categoriesState == FilterCategoriesState.Ready

    val filtered: List<CategorySheetItem> = remember(items, segment, query) { search(segment, query) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.bg,
        contentWindowInsets = { WindowInsets.navigationBars },
        dragHandle = { SheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(SHEET_HEIGHT_FRACTION),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = spacing.s6, end = spacing.s4, bottom = spacing.s4),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Filtrar movimientos",
                    style = type.titleM,
                    color = colors.textPrimary,
                )
                val closeInteraction: MutableInteractionSource = remember { MutableInteractionSource() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(spacing.s12)
                        .clickable(
                            interactionSource = closeInteraction,
                            indication = null,
                            onClick = onDismiss,
                        ),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(spacing.s8)
                            .clip(CircleShape)
                            .background(colors.surface1)
                            .border(spacing.hairline, colors.border, CircleShape)
                            .indication(closeInteraction, ripple()),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Cerrar",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(spacing.s3),
                        )
                    }
                }
            }

            if (isReady) {
                SearchField(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "Buscar entre $totalCount categorías",
                    modifier = Modifier
                        .padding(horizontal = spacing.s6)
                        .padding(bottom = spacing.s3),
                )
            }

            AmountRangeSection(
                minAmount = minAmount,
                maxAmount = maxAmount,
                onBoundClick = onAmountBoundClick,
                onBoundClear = onAmountBoundClear,
            )

            if (isReady) {
                Segmented(
                    options = listOf(
                        SegmentOption(value = CategoryType.Income, label = "Ingresos · $incomeCount"),
                        SegmentOption(value = CategoryType.Spend, label = "Gastos · $spendCount"),
                    ),
                    selected = segment,
                    onSelect = { segment = it },
                    modifier = Modifier.padding(horizontal = spacing.s6, vertical = spacing.s1),
                )

                Spacer(Modifier.height(spacing.s2))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    items(filtered, key = { it.id }) { item ->
                        SheetCategoryRow(
                            item = item,
                            onClick = {
                                onSelect(item.id)
                                onDismiss()
                            },
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    if (categoriesState == FilterCategoriesState.Unreadable) {
                        UnreadCallout(sentence = UNREAD_CATEGORIES)
                    }
                }
            }

            val footReserve: Dp = spacing.s3 + CtaHeight + spacing.s4
            if (hasActiveFilter) {
                OutlinedCta(
                    label = "Limpiar filtro",
                    onClick = {
                        onClear()
                        onDismiss()
                    },
                    modifier = Modifier.padding(
                        start = spacing.s4,
                        end = spacing.s4,
                        top = spacing.s3,
                        bottom = spacing.s4,
                    ),
                    leading = {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = null,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(spacing.s3),
                        )
                    },
                )
            } else {
                Spacer(Modifier.height(footReserve))
            }
        }
    }
}

@Composable
private fun SheetCategoryRow(item: CategorySheetItem, onClick: () -> Unit) {
    val colors: EmmColors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val icon: CategoryIcon = remember(item.iconId) { AppIconCatalog.findById(item.iconId) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (item.isActive) colors.surface1 else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.s6, vertical = spacing.s3),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.s4),
    ) {
        IconTile(icon = icon.icon, size = IconTileSize.Sm)

        Box(modifier = Modifier.weight(1f)) {
            CategoryTag(name = item.name, hue = colors.resolvedHue(item.colorId))
        }

        if (item.isActive) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(spacing.s6)
                    .clip(CircleShape)
                    .background(colors.surface3),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(spacing.s3),
                )
            }
        }
    }
}

@Composable
private fun AmountRangeSection(
    minAmount: Money?,
    maxAmount: Money?,
    onBoundClick: (AmountRangeTarget) -> Unit,
    onBoundClear: (AmountRangeTarget) -> Unit,
) {
    val column: Dp = LocalEmmSpacing.current.s6

    Column {
        SectionHeader(title = "Monto", level = SectionLevel.Group, column = column)
        PropertyBlock {
            AmountBoundRow(
                icon = Icons.Outlined.VerticalAlignBottom,
                label = "Mínimo",
                amount = minAmount,
                onClick = { onBoundClick(AmountRangeTarget.Min) },
                onClear = { onBoundClear(AmountRangeTarget.Min) },
            )
            AmountBoundRow(
                icon = Icons.Outlined.VerticalAlignTop,
                label = "Máximo",
                amount = maxAmount,
                onClick = { onBoundClick(AmountRangeTarget.Max) },
                onClear = { onBoundClear(AmountRangeTarget.Max) },
            )
        }
    }
}

@Composable
private fun AmountBoundRow(
    icon: ImageVector,
    label: String,
    amount: Money?,
    onClick: () -> Unit,
    onClear: () -> Unit,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    PropertyRow(
        icon = icon,
        label = label,
        action = LabeledAction(label = "Cambiar monto ${label.lowercase()}", onClick = onClick),
        column = spacing.s6,
        modifier = Modifier.heightIn(min = spacing.s12 + spacing.s2),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (amount == null) {
                PropertyValue(text = "Sin límite", tone = AmountTone.Mute)
            } else {
                PropertyValue(text = amount.balanceFormatted())
                ClearBoundButton(label = label, onClear = onClear)
            }
        }
    }
}

@Composable
private fun ClearBoundButton(label: String, onClear: () -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(spacing.s12)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClear,
            ),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(spacing.s6)
                .clip(CircleShape)
                .indication(interactionSource, ripple()),
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Quitar $label",
                tint = LocalEmmColors.current.textTertiary,
                modifier = Modifier.size(spacing.s4),
            )
        }
    }
}
