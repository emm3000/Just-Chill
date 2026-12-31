package com.emm.justchill.feature.profile

import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult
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
import com.emm.justchill.feature.profile.drive.googleFailureText
import com.emm.justchill.feature.profile.replace.toText
import org.koin.compose.viewmodel.koinViewModel

internal fun EntryProviderScope<NavKey>.bringCopyEntry(bindings: NavHostBindings) {
    entry<BringCopyRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        val vm: BringCopyViewModel = koinViewModel()
        val uriHandler: UriHandler = LocalUriHandler.current
        val state: BringCopyUiState by vm.state.collectAsStateWithLifecycle()

        val google: ManagedActivityResultLauncher<IntentSenderRequest, ActivityResult> =
            rememberLauncherForActivityResult(StartIntentSenderForResult()) {
                vm.onIntent(BringCopyIntent.GoogleClosed)
            }

        ScreenVisibilityEffect { isShown: Boolean -> vm.onIntent(BringCopyIntent.ScreenVisibilityChanged(isShown)) }
        PickedFileEffect(vm, bindings.results.pickedFile)
        EffectsWhenResumed(vm.effect) { effect: BringCopyEffect ->
            when (effect) {
                BringCopyEffect.PickFile ->
                    bindings.platform.requestImport { vm.onIntent(BringCopyIntent.PickerClosed) }

                is BringCopyEffect.OpenGoogle -> google.launch(IntentSenderRequest.Builder(effect.screen).build())

                is BringCopyEffect.TellGoogleFailed ->
                    bindings.showMessage(googleFailureText(effect.failure), EmmSnackbarTone.Error)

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
            onFromDriveClick = dropUnlessResumed { vm.onIntent(BringCopyIntent.SearchDriveClicked) },
            onFromFileClick = dropUnlessResumed { vm.onIntent(BringCopyIntent.ChooseFileClicked) },
            onUpdateAppClick = { bindings.openInBrowser(STORE_PAGE_URL, uriHandler) },
            onIntent = vm::onIntent,
        )
    }
}
