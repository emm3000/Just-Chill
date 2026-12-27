package com.emm.justchill.feature.report

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.format.monthLabel
import com.emm.justchill.core.presentation.format.monthYearLabel
import com.emm.justchill.core.ui.atoms.Eyebrow
import com.emm.justchill.core.ui.atoms.JcTopBar
import com.emm.justchill.core.ui.atoms.MonthSelector
import com.emm.justchill.core.ui.atoms.SegmentOption
import com.emm.justchill.core.ui.atoms.Segmented
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.TabReselectedEffect
import com.emm.justchill.core.ui.sheets.MonthPickerSheet
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmRadii
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.report.components.CategoryBarsCard
import com.emm.justchill.feature.report.components.ComparisonPill
import com.emm.justchill.feature.report.components.ShareReportButton
import com.emm.justchill.feature.report.components.TodayPill
import com.emm.justchill.feature.report.components.ToggleIncomeExpense
import com.emm.justchill.feature.report.components.TotalAmountHero
import com.emm.justchill.feature.report.components.TrendsContent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.datetime.Month
import org.koin.compose.viewmodel.koinViewModel

private val TopBarTileSize: Dp = 44.dp

private val EmptyStateTileSize: Dp = TopBarTileSize

@Composable
fun ReportScreen(
    modifier: Modifier = Modifier,
    onAddTransaction: () -> Unit = {},
    vm: ReportViewModel = koinViewModel(),
    reselections: Flow<BottomBarRoute> = emptyFlow(),
) {
    val state: ReportUiState by vm.state.collectAsStateWithLifecycle()

    ReportScreen(
        state = state,
        onAddTransaction = onAddTransaction,
        onIntent = vm::onIntent,
        modifier = modifier,
        reselections = reselections,
    )
}

@Composable
internal fun ReportScreen(
    state: ReportUiState,
    onAddTransaction: () -> Unit,
    onIntent: (ReportIntent) -> Unit,
    modifier: Modifier = Modifier,
    reselections: Flow<BottomBarRoute> = emptyFlow(),
) {
    val colors = LocalEmmColors.current
    val spacing = LocalEmmSpacing.current
    val scrollState: ScrollState = rememberScrollState()

    TabReselectedEffect(ReportRoute, reselections) { scrollState.animateScrollTo(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        ReportTopBar(onShare = { onIntent(ReportIntent.ShareReport) })

        val tabOptions = listOf(
            SegmentOption(ReportTab.Month, "Mes"),
            SegmentOption(ReportTab.Trends, "Tendencias ${TRENDS_WINDOW_MONTHS}m"),
        )
        Segmented(
            options = tabOptions,
            selected = state.selectedTab,
            onSelect = { onIntent(ReportIntent.SelectTab(it)) },
            modifier = Modifier.padding(horizontal = spacing.s4),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = spacing.s4),
            verticalArrangement = Arrangement.spacedBy(spacing.s5),
        ) {
            Spacer(Modifier.height(spacing.s4))

            when (state.selectedTab) {
                ReportTab.Month -> MonthContent(
                    state = state,
                    onIntent = onIntent,
                    onAddTransaction = onAddTransaction,
                    onLabelClick = { onIntent(ReportIntent.OnMonthSheetRequested) },
                )

                ReportTab.Trends -> TrendsContent(trends = state.trends)
            }

            Spacer(Modifier.height(spacing.s8))
        }
    }

    if (state.showMonthSheet) {
        MonthPickerSheet(
            current = state.month,
            onSelect = { selected -> onIntent(ReportIntent.SelectMonth(selected)) },
            onDismiss = { onIntent(ReportIntent.OnMonthSheetDismissed) },
        )
    }
}

@Composable
private fun MonthContent(
    state: ReportUiState,
    onIntent: (ReportIntent) -> Unit,
    onAddTransaction: () -> Unit,
    onLabelClick: () -> Unit,
) {
    val spacing = LocalEmmSpacing.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MonthSelector(
            label = state.month.monthYearLabel(),
            onPrevious = { onIntent(ReportIntent.PreviousMonth) },
            onNext = { onIntent(ReportIntent.NextMonth) },
            onLabelClick = onLabelClick,
        )
        if (!state.isCurrentMonth) {
            Spacer(Modifier.size(spacing.s2))
            TodayPill(onClick = { onIntent(ReportIntent.JumpToCurrent) })
        }
    }

    if (state.isMonthEmpty) {
        MonthEmptyState(month = state.month.monthYearLabel())
    } else {
        ToggleIncomeExpense(
            selected = state.selectedType,
            onSelect = { onIntent(ReportIntent.SelectType(it)) },
        )

        if (state.isEmpty) {
            EmptyState(
                type = state.selectedType,
                onAddTransaction = onAddTransaction,
            )
        } else {
            TotalHeroBlock(state = state)

            CategoryBarsCard(
                shares = state.shares,
                movementCount = state.movementCount,
                averageFormatted = state.averageFormatted,
            )

            ShareReportButton(onClick = { onIntent(ReportIntent.ShareReport) })
        }
    }
}

@Composable
private fun TotalHeroBlock(state: ReportUiState) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current
    val spacing: EmmSpacing = LocalEmmSpacing.current

    val eyebrowText = when (state.selectedType) {
        TransactionType.Income -> "TOTAL INGRESOS · ${state.month.monthLabel().uppercase()}"
        TransactionType.Spend -> "TOTAL GASTOS · ${state.month.monthLabel().uppercase()}"
    }

    Column(verticalArrangement = Arrangement.spacedBy(spacing.s2)) {
        Eyebrow(text = eyebrowText)
        TotalAmountHero(
            totalFormatted = state.totalFormatted,
            type = state.selectedType,
        )

        val pillText: String? = state.comparisonPillText
        val pillDescription: String? = state.comparisonPillDescription
        val comparisonTxt: String? = state.comparisonText
        if (pillText != null && pillDescription != null && comparisonTxt != null) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.s2),
                verticalArrangement = Arrangement.spacedBy(spacing.s2),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                ComparisonPill(
                    text = pillText,
                    description = pillDescription,
                    directionUp = state.comparisonDirectionUp,
                    isPositive = state.comparisonIsPositive,
                )
                Text(
                    text = comparisonTxt,
                    style = type.bodyM,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun ReportTopBar(onShare: () -> Unit) {
    JcTopBar(
        title = "Reporte",
        right = {
            TopBarTile(
                icon = Icons.Outlined.IosShare,
                contentDescription = "Compartir reporte",
                onClick = onShare,
            )
        },
        rightArtwork = TopBarTileSize,
    )
}

@Composable
private fun TopBarTile(icon: ImageVector, contentDescription: String, onClick: () -> Unit) {
    val colors = LocalEmmColors.current
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val shape: RoundedCornerShape = LocalEmmRadii.current.rM
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .size(spacing.s12)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(TopBarTileSize)
                .clip(shape)
                .background(colors.surface1)
                .border(width = spacing.hairline, color = colors.border, shape = shape)
                .indication(interactionSource, ripple()),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = colors.textPrimary,
                modifier = Modifier.size(spacing.s5),
            )
        }
    }
}

@Composable
private fun MonthEmptyState(month: String) {
    val colors = LocalEmmColors.current
    val typeTokens = LocalEmmType.current
    val spacing = LocalEmmSpacing.current
    val tileShape: RoundedCornerShape = LocalEmmRadii.current.rM

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = spacing.s12),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.s3),
    ) {
        Box(
            modifier = Modifier
                .size(EmptyStateTileSize)
                .clip(tileShape)
                .background(colors.surface1)
                .border(width = spacing.hairline, color = colors.border, shape = tileShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarMonth,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(spacing.s5),
            )
        }
        Text(
            text = "Sin movimientos en $month",
            style = typeTokens.headlineM,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "Anota un gasto o ingreso para empezar a ver tu reporte de este mes.",
            style = typeTokens.bodyM,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun EmptyState(type: TransactionType, onAddTransaction: () -> Unit) {
    val colors = LocalEmmColors.current
    val typeTokens = LocalEmmType.current
    val spacing = LocalEmmSpacing.current

    val title = when (type) {
        TransactionType.Income -> "Aún no registraste ingresos este mes"
        TransactionType.Spend -> "Aún no registraste gastos este mes"
    }
    val subtitle = "Anota el primero y vuelve al final del mes"
    val cta = when (type) {
        TransactionType.Income -> "Anotar ingreso"
        TransactionType.Spend -> "Anotar gasto"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = spacing.s12),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.s3),
    ) {
        Icon(
            imageVector = Icons.Outlined.Receipt,
            contentDescription = null,
            tint = colors.textTertiary,
            modifier = Modifier.size(spacing.s12),
        )
        Text(
            text = title,
            style = typeTokens.headlineM,
            color = colors.textPrimary,
        )
        Text(
            text = subtitle,
            style = typeTokens.bodyM,
            color = colors.textSecondary,
        )
        Spacer(Modifier.height(spacing.s4))
        val ctaShape: RoundedCornerShape = LocalEmmRadii.current.rXS
        val interactionSource = remember { MutableInteractionSource() }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .height(spacing.s12)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onAddTransaction,
                ),
        ) {
            Box(
                modifier = Modifier
                    .clip(ctaShape)
                    .background(colors.textPrimary)
                    .indication(interactionSource, ripple())
                    .padding(horizontal = spacing.s5, vertical = spacing.s3),
            ) {
                Text(
                    text = cta,
                    style = typeTokens.labelL,
                    color = colors.bg,
                )
            }
        }
    }
}

@Preview
@Composable
private fun ReportScreenMonthPreview() {
    EmmTheme {
        ReportScreen(
            state = ReportUiState(
                month = YearMonth(2026, Month.MAY),
                isCurrentMonth = true,
                selectedType = TransactionType.Income,
                selectedTab = ReportTab.Month,
                totalFormatted = "S/ 6,200.00",
                comparisonText = "vs. abril",
                comparisonDirectionUp = true,
                comparisonIsPositive = true,
                comparisonAmountFormatted = "S/ 660",
                comparisonPercent = 12,
                shares = listOf(
                    CategoryShare("1", "Sueldo", "S/ 4,500.00", 73, "red"),
                    CategoryShare("2", "Freelance", "S/ 1,200.00", 19, "blue"),
                    CategoryShare("3", "Ventas IG", "S/ 380.00", 6, "green"),
                    CategoryShare("4", "Yapes", "S/ 120.00", 2, "orange"),
                ),
                isEmpty = false,
                movementCount = 12,
                averageFormatted = "S/ 517",
            ),
            onAddTransaction = {},
            onIntent = {},
        )
    }
}

@Preview
@Composable
private fun ReportScreenMonthSpendPreview() {
    EmmTheme {
        ReportScreen(
            state = ReportUiState(
                month = YearMonth(2026, Month.MARCH),
                isCurrentMonth = false,
                selectedType = TransactionType.Spend,
                selectedTab = ReportTab.Month,
                totalFormatted = "S/ 4,580.00",
                comparisonText = "vs. marzo",
                comparisonDirectionUp = false,
                comparisonIsPositive = true,
                comparisonAmountFormatted = "S/ 220",
                comparisonPercent = 5,
                shares = listOf(
                    CategoryShare("1", "Comida", "S/ 1,840.00", 40, "red"),
                    CategoryShare("2", "Transporte", "S/ 920.00", 20, "blue"),
                    CategoryShare("3", "Ocio", "S/ 680.00", 15, "purple"),
                    CategoryShare("4", "Servicios", "S/ 540.00", 12, "orange"),
                    CategoryShare("5", "Salud", "S/ 340.00", 7, "green"),
                    CategoryShare("6", "Sin categoría", "S/ 260.00", 6, "gray"),
                ),
                isEmpty = false,
                movementCount = 26,
                averageFormatted = "S/ 176",
            ),
            onAddTransaction = {},
            onIntent = {},
        )
    }
}

@Preview
@Composable
private fun ReportScreenEmptyPreview() {
    EmmTheme {
        ReportScreen(
            state = ReportUiState(
                month = YearMonth(2026, Month.MAY),
                isCurrentMonth = true,
                selectedType = TransactionType.Income,
                shares = emptyList(),
                isEmpty = true,
                isMonthEmpty = true,
            ),
            onAddTransaction = {},
            onIntent = {},
        )
    }
}
