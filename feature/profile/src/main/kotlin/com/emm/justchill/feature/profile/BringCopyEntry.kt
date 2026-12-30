package com.emm.justchill.feature.profile

import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.feature.profile.choose.ChooseCopyRoute
import com.emm.justchill.feature.profile.replace.toText
import org.koin.compose.viewmodel.koinViewModel

internal fun EntryProviderScope<NavKey>.bringCopyEntry(bindings: NavHostBindings) {
    entry<BringCopyRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        val vm: BringCopyViewModel = koinViewModel()
        val uriHandler: UriHandler = LocalUriHandler.current
        val state: BringCopyUiState by vm.state.collectAsStateWithLifecycle()

        ScreenVisibilityEffect { isShown: Boolean -> vm.onIntent(BringCopyIntent.ScreenVisibilityChanged(isShown)) }
        PickedFileEffect(vm, bindings.results.pickedFile)
        EffectsWhenResumed(vm.effect) { effect: BringCopyEffect ->
            when (effect) {
                BringCopyEffect.PickFile ->
                    bindings.platform.requestImport { vm.onIntent(BringCopyIntent.PickerClosed) }

                is BringCopyEffect.PhoneFileReady ->
                    bindings.saveFile(effect.fileName, effect.json, vm) { result: FileSaveResult ->
                        vm.onIntent(BringCopyIntent.PhoneFileFinished(result))
                    }

                is BringCopyEffect.CopyLanded -> {
                    nav.startOverAtHome()
                    bindings.showMessage(effect.copy.toText(), EmmSnackbarTone.Success)
                }

                is BringCopyEffect.Notify -> bindings.show(effect.message)
            }
        }

        BringCopyScreen(
            state = state,
            isFileOnItsWay = bindings.results.pickedFile.pending != null,
            onBack = { nav.pop() },
            onFromIdentityClick = { nav.push(ChooseCopyRoute()) },
            onFromFileClick = dropUnlessResumed { vm.onIntent(BringCopyIntent.ChooseFileClicked) },
            onUpdateAppClick = { bindings.openInBrowser(STORE_PAGE_URL, uriHandler) },
            onIntent = vm::onIntent,
        )
    }
}
