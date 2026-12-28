package com.emm.justchill.feature.report.categoryreport

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.EmptyState
import com.emm.justchill.core.ui.atoms.FailedState
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.LoadingState
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors

@Composable
internal fun CategoryReportScreen(
    state: CategoryReportUiState,
    onIntent: (CategoryReportIntent) -> Unit,
    onOpenMovement: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val onRetry: () -> Unit = { onIntent(CategoryReportIntent.RetryClicked) }

    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        ScreenHeader(title = state.title, exit = HeaderExit.Back(onBack))
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when (val page: CategoryReportPage = state.page) {
                CategoryReportPage.Loading -> LoadingState()

                is CategoryReportPage.Failed -> FailedState(
                    title = "No pudimos leer esta categoría",
                    isRetrying = page.isRetrying,
                    onRetry = onRetry,
                )

                CategoryReportPage.DeletedCategory -> EmptyState(
                    title = "Esta categoría ya no existe",
                    text = "Lo que gastaste en ella sigue en Resumen, en «Sin categoría».",
                )

                is CategoryReportPage.Loaded -> CategoryReport(
                    report = page.report,
                    freshness = page.freshness,
                    onRetry = onRetry,
                    onOpenMovement = onOpenMovement,
                )
            }
        }
    }
}

@PreviewAtom
@Composable
private fun CategoryReportScreenPreview() {
    EmmTheme {
        CategoryReportScreen(
            state = CategoryReportUiState(
                openedAs = previewCategoryReport.name,
                page = CategoryReportPage.Loaded(previewCategoryReport),
            ),
            onIntent = {},
            onOpenMovement = {},
            onBack = {},
        )
    }
}
