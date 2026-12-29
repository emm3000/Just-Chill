package com.emm.justchill.feature.profile.choose

import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.feature.profile.identity.IdentityRoute
import com.emm.justchill.feature.profile.replace.ReplaceFailure
import com.emm.justchill.feature.profile.replace.toReplaceFailure
import com.emm.justchill.feature.profile.replace.toText
import kotlinx.coroutines.isActive
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

internal fun EntryProviderScope<NavKey>.chooseCopyEntry(
    bindings: NavHostBindings,
    onSignInClick: (AppNavigator) -> Unit,
    onUpdateAppClick: (UriHandler) -> Unit,
) {
    entry<ChooseCopyRoute> { route: ChooseCopyRoute ->
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        val uriHandler: UriHandler = LocalUriHandler.current
        val vm: ChooseCopyViewModel = koinViewModel { parametersOf(route) }
        val state: ChooseCopyUiState by vm.state.collectAsStateWithLifecycle()

        LifecycleResumeEffect(vm) {
            vm.onIntent(ChooseCopyIntent.PageShown)
            onPauseOrDispose {}
        }

        EffectsWhenResumed(vm.effect) { effect: ChooseCopyEffect ->
            when (effect) {
                is ChooseCopyEffect.PhoneFileReady ->
                    bindings.platform.requestExport(effect.fileName, effect.json) { result: FileSaveResult ->
                        vm.onIntent(ChooseCopyIntent.ExportFinished(result))
                        if (vm.isClosed()) bindings.showFailureOf(result)
                    }

                is ChooseCopyEffect.CopyLanded -> {
                    nav.startOverAtHome()
                    bindings.showMessage(effect.copy.toText(), EmmSnackbarTone.Success)
                }

                ChooseCopyEffect.Leave -> nav.pop()
            }
        }

        ChooseCopyScreen(
            state = state,
            actions = ChooseCopyActions(
                onBack = { nav.pop() },
                onSignIn = { onSignInClick(nav) },
                onChangeIdentity = { nav.push(IdentityRoute) },
                onUpdateApp = { onUpdateAppClick(uriHandler) },
                onIntent = vm::onIntent,
            ),
        )
    }
}

private fun ChooseCopyViewModel.isClosed(): Boolean = !viewModelScope.isActive

private fun NavHostBindings.showFailureOf(result: FileSaveResult) {
    result.toReplaceFailure()?.let { failure: ReplaceFailure -> showMessage(failure.toText(), EmmSnackbarTone.Error) }
}
