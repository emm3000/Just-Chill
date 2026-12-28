package com.emm.justchill.feature.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.navigation.NavHostBindings
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun BringCopyHost(
    bindings: NavHostBindings,
    onCopyLand: () -> Unit,
    page: @Composable (isBringing: Boolean, onBringCopy: () -> Unit) -> Unit,
) {
    val vm: ProfileViewModel = koinViewModel()
    val uriHandler: UriHandler = LocalUriHandler.current
    val state: ProfileUiState by vm.state.collectAsStateWithLifecycle()

    ScreenVisibilityEffect(vm)
    PickedFileEffect(vm, bindings.results.pickedFile)
    EffectsWhenResumed(vm.effect) { effect: ProfileEffect ->
        if (effect.isCopyLanded()) onCopyLand()
        bindings.handle(effect, vm::onIntent)
    }

    page(state.op == ProfileOp.Importing) { vm.onIntent(ProfileIntent.BringCopyClicked) }
    SheetOfACopy(
        dialog = state.dialog,
        onIntent = vm::onIntent,
        onUpdateAppClick = {
            vm.onIntent(ProfileIntent.DialogDismissed)
            bindings.openInBrowser(STORE_PAGE_URL, uriHandler)
        },
    )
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
        ProfileDialog.Backup,
        ProfileDialog.Identity,
        ProfileDialog.Theme,
        ProfileDialog.DeleteAccount,
        -> Unit
    }
}

private fun ProfileEffect.isCopyLanded(): Boolean = this is ProfileEffect.Notify && message is ProfileMessage.ImportDone
