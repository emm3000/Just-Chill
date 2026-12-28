package com.emm.justchill.feature.report

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.feature.report.categoryreport.CategoryReportIntent
import com.emm.justchill.feature.report.categoryreport.CategoryReportScreen
import com.emm.justchill.feature.report.categoryreport.CategoryReportUiState
import com.emm.justchill.feature.report.categoryreport.CategoryReportViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.number
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

fun EntryProviderScope<NavKey>.reportEntries(
    bindings: NavHostBindings,
    onOpenMovement: (AppNavigator, String) -> Unit,
) {
    entry<ReportRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        ReportEntry(
            onShareText = { text: String -> bindings.platform.onShareText(ReportCopy.SHARE, text) },
            onOpenCategory = { month: YearMonth, category: CategorySpendUi -> nav.push(category.routeIn(month)) },
            reselections = bindings.tabStacks.reselections,
        )
    }

    entry<CategoryReportRoute> { key: CategoryReportRoute ->
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        CategoryReportEntry(
            route = key,
            onOpenMovement = { transactionId: String -> onOpenMovement(nav, transactionId) },
            onBack = { nav.pop() },
        )
    }
}

private fun CategorySpendUi.routeIn(month: YearMonth): CategoryReportRoute = CategoryReportRoute(
    categoryId = categoryId,
    categoryName = name,
    year = month.year,
    monthNumber = month.month.number,
)

@Composable
private fun ReportEntry(
    onShareText: (String) -> Unit,
    onOpenCategory: (YearMonth, CategorySpendUi) -> Unit,
    reselections: Flow<BottomBarRoute>,
) {
    val vm: ReportViewModel = koinViewModel()

    LifecycleStartEffect(vm) {
        vm.onIntent(ReportIntent.ScreenShown)
        onStopOrDispose { vm.onIntent(ReportIntent.ScreenHidden) }
    }

    EffectsWhenResumed(vm.effect) { effect: ReportEffect ->
        when (effect) {
            is ReportEffect.ShareReport -> onShareText(effect.text)
        }
    }

    ReportScreen(vm = vm, onOpenCategory = onOpenCategory, reselections = reselections)
}

@Composable
private fun CategoryReportEntry(route: CategoryReportRoute, onOpenMovement: (String) -> Unit, onBack: () -> Unit) {
    val vm: CategoryReportViewModel = koinViewModel { parametersOf(route) }
    val state: CategoryReportUiState by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(vm) { vm.onIntent(CategoryReportIntent.ScreenShown) }

    CategoryReportScreen(
        state = state,
        onIntent = vm::onIntent,
        onOpenMovement = onOpenMovement,
        onBack = onBack,
    )
}
