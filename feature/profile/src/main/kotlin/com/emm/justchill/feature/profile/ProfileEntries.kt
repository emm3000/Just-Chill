package com.emm.justchill.feature.profile

import android.content.ClipData
import android.os.Build
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.toClipEntry
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.presentation.error.toUserMessage
import com.emm.justchill.core.ui.atoms.EmmDialog
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.atoms.IconBtnTone
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.PickedBackup
import com.emm.justchill.core.ui.navigation.ResultSlot
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.profile.privacy.PrivacyPolicyRoute
import com.emm.justchill.feature.profile.privacy.PrivacyPolicyScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

fun EntryProviderScope<NavKey>.profileEntries(
    bindings: NavHostBindings,
    appVersion: String,
    commitHash: String,
    onCategoriesClick: (AppNavigator) -> Unit,
    onLoansClick: (AppNavigator) -> Unit,
    onAboutClick: (AppNavigator) -> Unit,
    onSignInClick: (AppNavigator) -> Unit,
) {
    entry<ProfileRoute> {
        ProfileEntry(
            bindings = bindings,
            appVersion = appVersion,
            commitHash = commitHash,
            onCategoriesClick = onCategoriesClick,
            onLoansClick = onLoansClick,
            onAboutClick = onAboutClick,
            onSignInClick = onSignInClick,
        )
    }

    entry<PrivacyPolicyRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        PrivacyPolicyScreen(
            onBack = { nav.pop() },
        )
    }
}

@Composable
private fun ProfileEntry(
    bindings: NavHostBindings,
    appVersion: String,
    commitHash: String,
    onCategoriesClick: (AppNavigator) -> Unit,
    onLoansClick: (AppNavigator) -> Unit,
    onAboutClick: (AppNavigator) -> Unit,
    onSignInClick: (AppNavigator) -> Unit,
) {
    val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
    val vm: ProfileViewModel = koinViewModel()
    val profileState by vm.state.collectAsStateWithLifecycle()
    val clipboard: Clipboard = LocalClipboard.current
    val clipboardScope: CoroutineScope = rememberCoroutineScope()

    DisposableEffect(vm) {
        vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = true))
        onDispose { vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown = false)) }
    }

    LaunchedEffect(vm) {
        vm.effect.collect { effect ->
            when (effect) {
                is ProfileEffect.ShowError -> bindings.showMessage(effect.error.toUserMessage(), EmmSnackbarTone.Error)

                is ProfileEffect.ShowReadError ->
                    bindings.showMessage(effect.error.toUserMessage(), EmmSnackbarTone.Error) { false }

                is ProfileEffect.ExportReady -> bindings.platform.requestExport(effect.fileName, effect.json) { saved ->
                    vm.onIntent(ProfileIntent.ExportFinished(saved))
                }

                is ProfileEffect.CsvReady -> bindings.platform.shareCsv(effect.fileName, effect.content) {
                    vm.onIntent(ProfileIntent.CsvShareFailed(effect.scope))
                }

                is ProfileEffect.Notify -> bindings.showMessage(
                    text = effect.message.toText(),
                    tone = effect.message.tone(),
                    isStillTrue = effect::isWorthReadingLater,
                )
            }
        }
    }

    bindings.results.pickedBackup.pending?.let { backup ->
        ImportConfirmationDialog(
            fileName = backup.fileName,
            onConfirm = {
                if (bindings.results.pickedBackup.settle(backup)) vm.onIntent(ProfileIntent.ImportJson(backup.json))
            },
            onDismiss = { bindings.results.pickedBackup.settle(backup) },
        )
    }

    ProfileScreen(
        state = profileState,
        appVersion = appVersion,
        commitHash = commitHash,
        onCategoriesClick = { onCategoriesClick(nav) },
        onLoansClick = { onLoansClick(nav) },
        onAboutClick = { onAboutClick(nav) },
        onExportClick = { vm.onIntent(ProfileIntent.ExportClicked) },
        onBackupExportClick = {
            vm.onIntent(ProfileIntent.DialogDismissed)
            if (bindings.platform.supportsBackup) vm.onIntent(ProfileIntent.ExportRequested)
        },
        onCsvExportClick = { scope -> vm.onIntent(ProfileIntent.CsvExportRequested(scope)) },
        onCsvFailureShow = { vm.onIntent(ProfileIntent.CsvFailureShown) },
        onImportClick = { vm.onIntent(ProfileIntent.ImportClicked) },
        onImportConfirm = {
            vm.onIntent(ProfileIntent.DialogDismissed)
            if (bindings.platform.supportsBackup) bindings.platform.requestImport()
        },
        onDialogDismiss = { vm.onIntent(ProfileIntent.DialogDismissed) },
        onPrivacyClick = {
            if (bindings.platform.supportsPrivacyPolicy) nav.push(PrivacyPolicyRoute)
        },
        onSignInClick = { onSignInClick(nav) },
        onSignOutClick = { vm.onIntent(ProfileIntent.SignOut) },
        onDeleteAccountClick = { vm.onIntent(ProfileIntent.DeleteAccountClicked) },
        onDeleteAccountConfirm = { vm.onIntent(ProfileIntent.DeleteAccountConfirmed) },
        onBackUpNowClick = { vm.onIntent(ProfileIntent.BackUpNow) },
        onVerifyBackupClick = { vm.onIntent(ProfileIntent.VerifyBackup) },
        onAcknowledgeBackupDestinationClick = {
            vm.onIntent(ProfileIntent.AcknowledgeBackupDestination)
        },
        onCopyCommitHashClick = {
            clipboardScope.launch { copyCommitHash(clipboard, commitHash, bindings) }
        },
        reselections = bindings.tabStacks.reselections,
    )
}

private fun ResultSlot<PickedBackup>.settle(backup: PickedBackup): Boolean {
    val isStillOffered: Boolean = pending === backup
    if (isStillOffered) clear()
    return isStillOffered
}

private fun ProfileMessage.tone(): EmmSnackbarTone = when (this) {
    ProfileMessage.ExportFailed,
    ProfileMessage.ExportIncomplete,
    ProfileMessage.CsvExportFailed,
    ProfileMessage.ImportFailed,
    ProfileMessage.OperationInProgress,
    is ProfileMessage.BackupFailed,
    ProfileMessage.BackupNeedsAccount,
    ProfileMessage.BackupNeedsDisclosure,
    ProfileMessage.BackupVerifyFailed,
    is ProfileMessage.BackupNotVerified,
    -> EmmSnackbarTone.Error

    ProfileMessage.SessionClosed,
    ProfileMessage.SessionClosedLocallyOnly,
    ProfileMessage.AccountDeleted,
    ProfileMessage.ExportDone,
    is ProfileMessage.ImportDone,
    ProfileMessage.BackupDone,
    is ProfileMessage.BackupVerified,
    -> EmmSnackbarTone.Success
}

private const val COMMIT_HASH_CLIP_LABEL = "Commit hash"

private suspend fun copyCommitHash(clipboard: Clipboard, commitHash: String, bindings: NavHostBindings) {
    clipboard.setClipEntry(ClipData.newPlainText(COMMIT_HASH_CLIP_LABEL, commitHash).toClipEntry())
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        bindings.showMessage("Copiamos el hash del commit", EmmSnackbarTone.Success) { false }
    }
}

@Composable
private fun ImportConfirmationDialog(fileName: String?, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    EmmDialog(
        title = "¿Reemplazar tu data?",
        confirmLabel = "Reemplazar todo",
        onConfirm = onConfirm,
        dismissLabel = "Cancelar",
        onDismiss = onDismiss,
        confirmTone = IconBtnTone.Danger,
        content = {
            Text(
                text = importReplacementText(fileName),
                style = LocalEmmType.current.bodyM,
                color = LocalEmmColors.current.textSecondary,
            )
        },
    )
}
