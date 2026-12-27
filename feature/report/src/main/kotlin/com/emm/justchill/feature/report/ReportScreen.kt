package com.emm.justchill.feature.report

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.format.monthYearLabel
import com.emm.justchill.core.ui.atoms.IconBtn
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.PageHeader
import com.emm.justchill.core.ui.atoms.SegmentOption
import com.emm.justchill.core.ui.atoms.Segmented
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.TabReselectedEffect
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.sheets.MonthPickerSheet
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.report.components.MonthContent
import com.emm.justchill.feature.report.components.TrendsContent
import com.emm.justchill.feature.report.components.previewMonthlyBars
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.datetime.Month
import org.koin.compose.viewmodel.koinViewModel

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
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val scrollState: ScrollState = rememberScrollState()

    TabReselectedEffect(ReportRoute, reselections) { scrollState.animateScrollTo(0) }

    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.s4),
        modifier = modifier
            .fillMaxSize()
            .background(LocalEmmColors.current.bg)
            .verticalScroll(scrollState)
            .padding(top = spacing.s4, bottom = spacing.s8),
    ) {
        ReportHeader(state = state, onIntent = onIntent)
        ReportTabs(selected = state.selectedTab, onSelect = { tab -> onIntent(ReportIntent.SelectTab(tab)) })

        when (state.selectedTab) {
            ReportTab.Month -> MonthContent(state = state, onIntent = onIntent, onAddTransaction = onAddTransaction)
            ReportTab.Trends -> TrendsContent(trends = state.trends)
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
private fun ReportHeader(state: ReportUiState, onIntent: (ReportIntent) -> Unit) {
    val title: String = when (state.selectedTab) {
        ReportTab.Month -> state.month.monthYearLabel()
        ReportTab.Trends -> "Últimos $TRENDS_WINDOW_MONTHS meses"
    }
    val titleAction: LabeledAction? = when (state.selectedTab) {
        ReportTab.Month -> LabeledAction(
            label = "Cambiar de mes",
            onClick = { onIntent(ReportIntent.OnMonthSheetRequested) },
        )

        ReportTab.Trends -> null
    }

    PageHeader(title = title, titleAction = titleAction) {
        IconBtn(
            icon = Icons.Outlined.IosShare,
            onClick = { onIntent(ReportIntent.ShareReport) },
            contentDescription = ReportCopy.SHARE,
            enabled = state.canShare,
        )
    }
}

@Composable
private fun ReportTabs(selected: ReportTab, onSelect: (ReportTab) -> Unit) {
    val options: List<SegmentOption<ReportTab>> = listOf(
        SegmentOption(ReportTab.Month, "Mes"),
        SegmentOption(ReportTab.Trends, "Tendencias"),
    )

    Segmented(
        options = options,
        selected = selected,
        onSelect = onSelect,
        modifier = Modifier.padding(horizontal = LocalEmmSpacing.current.s4),
    )
}

@PreviewAtom
@Composable
private fun ReportScreenMonthPreview() {
    EmmTheme {
        ReportScreen(
            state = ReportUiState(
                month = YearMonth(year = 2026, month = Month.DECEMBER),
                isCurrentMonth = true,
                isLoaded = true,
                totalFormatted = "S/\u00A01,284.50",
                comparisonText = "vs Noviembre",
                comparisonDirectionUp = false,
                comparisonIsPositive = true,
                comparisonAmountFormatted = "S/\u00A0206",
                comparisonExactFormatted = "S/\u00A0205.70",
                comparisonPercent = 13,
                shares = listOf(
                    CategoryShare("1", "Casa", "S/\u00A0462", percentage = 36, colorKey = "blue"),
                    CategoryShare("2", "Comida", "S/\u00A0399", percentage = 31, colorKey = "red"),
                    CategoryShare(null, ReportCopy.UNCATEGORIZED, "S/\u00A050", percentage = 4, colorKey = null),
                ),
                movementCount = 27,
                averageFormatted = "S/\u00A048",
                trends = TrendsUiData(monthlyBars = previewMonthlyBars),
            ),
            onAddTransaction = {},
            onIntent = {},
        )
    }
}

@PreviewAtom
@Composable
private fun ReportScreenEmptyPreview() {
    EmmTheme {
        ReportScreen(
            state = ReportUiState(
                month = YearMonth(year = 2026, month = Month.MAY),
                isLoaded = true,
                isEmpty = true,
                isMonthEmpty = true,
            ),
            onAddTransaction = {},
            onIntent = {},
        )
    }
}
