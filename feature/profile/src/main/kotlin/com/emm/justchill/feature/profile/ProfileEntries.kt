package com.emm.justchill.feature.profile

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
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
import com.emm.justchill.feature.profile.privacy.FULL_POLICY_URL
import com.emm.justchill.feature.profile.privacy.PrivacyPolicyRoute
import com.emm.justchill.feature.profile.privacy.PrivacyPolicyScreen
import com.emm.justchill.feature.profile.privacy.tryOpen
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

private const val NO_BROWSER: String = "No encontramos un navegador en tu teléfono."

fun EntryProviderScope<NavKey>.profileEntries(
    bindings: NavHostBindings,
    appVersion: String,
    onCategoriesClick: (AppNavigator) -> Unit,
    onAccountsClick: (AppNavigator) -> Unit,
    onLoansClick: (AppNavigator) -> Unit,
    onSignInClick: (AppNavigator) -> Unit,
) {
    entry<ProfileRoute> {
        ProfileEntry(
            bindings = bindings,
            appVersion = appVersion,
            onCategoriesClick = onCategoriesClick,
            onAccountsClick = onAccountsClick,
            onLoansClick = onLoansClick,
            onSignInClick = onSignInClick,
        )
    }

    entry<PrivacyPolicyRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        val backupAvailability: BackupAvailability = koinInject()
        val uriHandler: UriHandler = LocalUriHandler.current
        PrivacyPolicyScreen(
            isCloudBackupAvailable = backupAvailability.isAvailable,
            onBack = { nav.pop() },
            onFullPolicyClick = {
                if (!uriHandler.tryOpen(FULL_POLICY_URL)) bindings.showMessage(NO_BROWSER, EmmSnackbarTone.Error)
            },
        )
    }
}

@Composable
private fun ProfileEntry(
    bindings: NavHostBindings,
    appVersion: String,
    onCategoriesClick: (AppNavigator) -> Unit,
    onAccountsClick: (AppNavigator) -> Unit,
    onLoansClick: (AppNavigator) -> Unit,
    onSignInClick: (AppNavigator) -> Unit,
) {
    val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
    val vm: ProfileViewModel = koinViewModel()
    val profileState by vm.state.collectAsStateWithLifecycle()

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
        onCategoriesClick = { onCategoriesClick(nav) },
        onAccountsClick = { onAccountsClick(nav) },
        onLoansClick = { onLoansClick(nav) },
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
        onIdentityClick = { vm.onIntent(ProfileIntent.IdentityClicked) },
        onSignOutClick = { vm.onIntent(ProfileIntent.SignOut) },
        onDeleteAccountClick = { vm.onIntent(ProfileIntent.DeleteAccountClicked) },
        onDeleteAccountConfirm = { vm.onIntent(ProfileIntent.DeleteAccountConfirmed) },
        onBackupClick = { vm.onIntent(ProfileIntent.BackupClicked) },
        onBackUpNowClick = { vm.onIntent(ProfileIntent.BackUpNow) },
        onVerifyBackupClick = { vm.onIntent(ProfileIntent.VerifyBackup) },
        onAcknowledgeBackupDestinationClick = {
            vm.onIntent(ProfileIntent.AcknowledgeBackupDestination)
        },
        onThemeClick = { vm.onIntent(ProfileIntent.ThemeClicked) },
        onThemeChoose = { choice -> vm.onIntent(ProfileIntent.ThemeChosen(choice)) },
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
