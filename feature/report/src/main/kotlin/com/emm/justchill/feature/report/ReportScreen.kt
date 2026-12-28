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
import com.emm.justchill.core.ui.navigation.TabReselectedEffect
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.sheets.MonthPickerSheet
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.report.components.MonthReport
import com.emm.justchill.feature.report.components.previewMonthReport
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun ReportScreen(
    vm: ReportViewModel,
    modifier: Modifier = Modifier,
    reselections: Flow<BottomBarRoute> = emptyFlow(),
) {
    val state: ReportUiState by vm.state.collectAsStateWithLifecycle()

    ReportContent(state = state, onIntent = vm::onIntent, modifier = modifier, reselections = reselections)
}

@Composable
internal fun ReportContent(
    state: ReportUiState,
    onIntent: (ReportIntent) -> Unit,
    modifier: Modifier = Modifier,
    reselections: Flow<BottomBarRoute> = emptyFlow(),
) {
    val scrollState: ScrollState = rememberScrollState()

    TabReselectedEffect(ReportRoute, reselections) { scrollState.animateScrollTo(0) }

    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        ReportHeader(state = state, onIntent = onIntent)
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when (val page: ReportPage = state.page) {
                ReportPage.Loading -> LoadingState()

                ReportPage.Failed -> FailedState(
                    title = "No pudimos leer este mes",
                    isRetrying = state.isRetrying,
                    onRetry = { onIntent(ReportIntent.RetryClicked) },
                )

                ReportPage.EmptyLedger -> EmptyState(
                    title = "Aún no hay qué resumir",
                    text = "Con tu primer gasto verás aquí en qué se va tu plata y cómo cambia de un mes a otro.",
                )

                is ReportPage.Loaded -> LoadedPage(
                    page = page,
                    isRetrying = state.isRetrying,
                    scrollState = scrollState,
                    onIntent = onIntent,
                )
            }
        }
    }

    if (state.isMonthSheetOpen) {
        MonthPickerSheet(
            current = state.month,
            onSelect = { month: YearMonth -> onIntent(ReportIntent.MonthSelected(month)) },
            onDismiss = { onIntent(ReportIntent.MonthSheetDismissed) },
        )
    }
}

@Composable
private fun ReportHeader(state: ReportUiState, onIntent: (ReportIntent) -> Unit) {
    val share: @Composable RowScope.() -> Unit = {
        HeaderButton(
            icon = Icons.Rounded.Share,
            contentDescription = ReportCopy.SHARE,
            onClick = { onIntent(ReportIntent.ShareClicked) },
        )
    }

    ScreenHeader(
        title = reportTitle(state.month, state.currentMonth),
        titleAction = LabeledAction(
            label = "Cambiar de mes",
            onClick = { onIntent(ReportIntent.MonthTitleClicked) },
        ),
        actions = if (state.page is ReportPage.Loaded) share else null,
    )
}

@Composable
private fun LoadedPage(
    page: ReportPage.Loaded,
    isRetrying: Boolean,
    scrollState: ScrollState,
    onIntent: (ReportIntent) -> Unit,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(modifier = Modifier.fillMaxSize().verticalScroll(scrollState).padding(bottom = spacing.s8)) {
        if (page.isOutdated) {
            OutdatedRowsNotice(
                text = "No pudimos volver a leer este mes.",
                isRetrying = isRetrying,
                onRetry = { onIntent(ReportIntent.RetryClicked) },
                modifier = Modifier.padding(horizontal = spacing.s5, vertical = spacing.s2),
            )
        }
        MonthReport(page.report)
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
        )
    }
}
