package com.emm.justchill.feature.report

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.ui.atoms.EmptyState
import com.emm.justchill.core.ui.atoms.FailedState
import com.emm.justchill.core.ui.atoms.HeaderButton
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.LoadingState
import com.emm.justchill.core.ui.atoms.OutdatedRowsNotice
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.BottomBarSpace
import com.emm.justchill.core.ui.navigation.CloseWhenATapCoversThePage
import com.emm.justchill.core.ui.navigation.TabReselectedEffect
import com.emm.justchill.core.ui.navigation.rememberTapsWhenResumed
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.report.components.MonthReport
import com.emm.justchill.feature.report.components.ReportMonthSheet
import com.emm.justchill.feature.report.components.previewMonthReport
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun ReportScreen(
    vm: ReportViewModel,
    onOpenCategory: (YearMonth, CategorySpendUi) -> Unit,
    modifier: Modifier = Modifier,
    reselections: Flow<BottomBarRoute> = emptyFlow(),
) {
    val state: ReportUiState by vm.state.collectAsStateWithLifecycle()

    ReportContent(
        state = state,
        onIntent = vm::onIntent,
        onOpenCategory = onOpenCategory,
        modifier = modifier,
        reselections = reselections,
    )
}

@Composable
internal fun ReportContent(
    state: ReportUiState,
    onIntent: (ReportIntent) -> Unit,
    onOpenCategory: (YearMonth, CategorySpendUi) -> Unit,
    modifier: Modifier = Modifier,
    reselections: Flow<BottomBarRoute> = emptyFlow(),
) {
    val scrollState: ScrollState = key(state.placeKey) { rememberScrollState() }
    val aboveTheBar: Modifier = Modifier.padding(bottom = BottomBarSpace)

    TabReselectedEffect(ReportRoute, reselections) { scrollState.animateScrollTo(0) }

    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        ReportHeader(state = state, onIntent = onIntent)
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when (val page: ReportPage = state.page) {
                ReportPage.Loading -> LoadingState(aboveTheBar)

                is ReportPage.Failed -> FailedState(
                    title = "No pudimos leer este mes",
                    isRetrying = page.isRetrying,
                    onRetry = { onIntent(ReportIntent.RetryClicked) },
                    modifier = aboveTheBar,
                )

                ReportPage.EmptyLedger -> EmptyState(
                    title = "Aún no hay qué resumir",
                    text = "Con tu primer gasto verás aquí en qué se va tu plata y cómo cambia de un mes a otro.",
                    modifier = aboveTheBar,
                )

                is ReportPage.Loaded -> LoadedPage(
                    page = page,
                    scrollState = scrollState,
                    onIntent = onIntent,
                    onOpenCategory = onOpenCategory,
                )
            }
        }
    }

    if (state.isMonthSheetOpen) OpenMonthSheet(state, onIntent)
}

@Composable
private fun OpenMonthSheet(state: ReportUiState, onIntent: (ReportIntent) -> Unit) {
    val onDismiss: () -> Unit = { onIntent(ReportIntent.MonthSheetDismissed) }

    if (state.pickableMonths.isEmpty()) {
        CloseWhenATapCoversThePage(onDismiss)
    } else {
        ReportMonthSheet(
            months = state.pickableMonths,
            chosen = state.month,
            currentMonth = state.currentMonth,
            onPick = { month: YearMonth -> onIntent(ReportIntent.MonthSelected(month)) },
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun ReportHeader(state: ReportUiState, onIntent: (ReportIntent) -> Unit) {
    val onOpen: (ReportIntent) -> Unit = rememberTapsWhenResumed(onIntent)
    val share: @Composable RowScope.() -> Unit = {
        HeaderButton(
            icon = Icons.Rounded.Share,
            contentDescription = ReportCopy.SHARE,
            onClick = { onOpen(ReportIntent.ShareClicked) },
        )
    }

    ScreenHeader(
        title = reportTitle(state.month, state.currentMonth),
        titleAction = LabeledAction(
            label = "Cambiar de mes",
            onClick = { onOpen(ReportIntent.MonthTitleClicked) },
        ),
        actions = when (state.page) {
            is ReportPage.Loaded -> share
            ReportPage.Loading, ReportPage.EmptyLedger, is ReportPage.Failed -> null
        },
    )
}

@Composable
private fun LoadedPage(
    page: ReportPage.Loaded,
    scrollState: ScrollState,
    onIntent: (ReportIntent) -> Unit,
    onOpenCategory: (YearMonth, CategorySpendUi) -> Unit,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(bottom = BottomBarSpace + spacing.s8),
    ) {
        if (page.freshness != ReportFreshness.UpToDate) {
            OutdatedRowsNotice(
                text = "No pudimos volver a leer este mes.",
                isRetrying = page.freshness == ReportFreshness.RetryingOutdated,
                onRetry = { onIntent(ReportIntent.RetryClicked) },
                modifier = Modifier.padding(horizontal = spacing.s5, vertical = spacing.s2),
            )
        }
        MonthReport(
            report = page.report,
            onCategoryClick = { category: CategorySpendUi -> onOpenCategory(page.report.month, category) },
        )
    }
}

@PreviewAtom
@Composable
private fun ReportContentPreview() {
    EmmTheme {
        ReportContent(
            state = ReportUiState(
                month = previewMonthReport.month,
                currentMonth = previewMonthReport.month,
                page = ReportPage.Loaded(previewMonthReport),
            ),
            onIntent = {},
            onOpenCategory = { _, _ -> },
        )
    }
}
