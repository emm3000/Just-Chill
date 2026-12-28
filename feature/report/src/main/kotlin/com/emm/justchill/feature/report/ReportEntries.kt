package com.emm.justchill.feature.report

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.navigation.NavHostBindings
import kotlinx.coroutines.flow.Flow
import org.koin.compose.viewmodel.koinViewModel

fun EntryProviderScope<NavKey>.reportEntries(bindings: NavHostBindings) {
    entry<ReportRoute> {
        ReportEntry(
            onShareText = { text: String -> bindings.platform.onShareText(ReportCopy.SHARE, text) },
            reselections = bindings.tabStacks.reselections,
        )
    }
}

@Composable
private fun ReportEntry(onShareText: (String) -> Unit, reselections: Flow<BottomBarRoute>) {
    val vm: ReportViewModel = koinViewModel()

    LaunchedEffect(vm) { vm.onIntent(ReportIntent.ScreenShown) }

    EffectsWhenResumed(vm.effect) { effect: ReportEffect ->
        when (effect) {
            is ReportEffect.ShareReport -> onShareText(effect.text)
        }
    }

    ReportScreen(vm = vm, reselections = reselections)
}
