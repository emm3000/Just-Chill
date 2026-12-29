package com.emm.justchill.feature.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.core.ui.navigation.rememberTapsWhenResumed
import com.emm.justchill.feature.profile.choose.ChooseCopyRoute
import com.emm.justchill.feature.profile.replace.ReplaceSheet
import org.koin.compose.viewmodel.koinViewModel

internal fun EntryProviderScope<NavKey>.bringCopyEntry(bindings: NavHostBindings) {
    entry<BringCopyRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        val vm: ProfileViewModel = koinViewModel()
        val uriHandler: UriHandler = LocalUriHandler.current
        val state: ProfileUiState by vm.state.collectAsStateWithLifecycle()
        val onPickTap: (ProfileIntent.BringCopyClicked) -> Unit = rememberTapsWhenResumed(vm::onIntent)
        val isFileOnItsWay: Boolean = bindings.results.pickedFile.pending != null

        ScreenVisibilityEffect(vm)
        PickedFileEffect(vm, bindings.results.pickedFile)
        EffectsWhenResumed(vm.effect) { effect: ProfileEffect ->
            if (effect is ProfileEffect.Notify && effect.message is ProfileMessage.ImportDone) nav.startOverAtHome()
            bindings.handle(effect, vm)
        }

        BringCopyScreen(
            isCloudBackupAvailable = state.isCloudBackupAvailable,
            isBringing = isFileOnItsWay || state.op == ProfileOp.Importing,
            onBack = { nav.pop() },
            onFromIdentityClick = { nav.push(ChooseCopyRoute()) },
            onFromFileClick = { onPickTap(ProfileIntent.BringCopyClicked) },
        )
        SheetOfACopy(
            dialog = state.dialog,
            onIntent = vm::onIntent,
            onUpdateAppClick = {
                vm.onIntent(ProfileIntent.DialogDismissed)
                bindings.openInBrowser(STORE_PAGE_URL, uriHandler)
            },
        )
    }
}

@Composable
private fun SheetOfACopy(dialog: ProfileDialog, onIntent: (ProfileIntent) -> Unit, onUpdateAppClick: () -> Unit) {
    when (dialog) {
        is ProfileDialog.Replace -> ReplaceSheet(
            question = dialog.question,
            onSaveFirst = { onIntent(ProfileIntent.SavePhoneFirstClicked) },
            onConfirm = { onIntent(ProfileIntent.ReplaceConfirmed) },
            onDismiss = { onIntent(ProfileIntent.DialogDismissed) },
        )

        is ProfileDialog.FileRefused -> FileRefusedSheet(
            reason = dialog.reason,
            onChooseAnother = { onIntent(ProfileIntent.BringCopyClicked) },
            onUpdateApp = onUpdateAppClick,
            onDismiss = { onIntent(ProfileIntent.DialogDismissed) },
        )

        ProfileDialog.None,
        ProfileDialog.Export,
        ProfileDialog.Theme,
        ProfileDialog.CloudConsent,
        -> Unit
    }
}
