package com.emm.justchill.feature.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.CloseWhenThePageIsCovered
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.core.ui.navigation.rememberTapsWhenResumed
import com.emm.justchill.feature.profile.choose.ChooseCopyRoute
import com.emm.justchill.feature.profile.choose.chooseCopyEntry
import com.emm.justchill.feature.profile.cloud.CloudCopyAction
import com.emm.justchill.feature.profile.cloud.CloudCopyRoute
import com.emm.justchill.feature.profile.cloud.cloudCopyEntry
import com.emm.justchill.feature.profile.cloud.rememberSignInDoor
import com.emm.justchill.feature.profile.cloud.run
import com.emm.justchill.feature.profile.identity.IdentityRoute
import com.emm.justchill.feature.profile.identity.identityEntry
import com.emm.justchill.feature.profile.privacy.FULL_POLICY_URL
import com.emm.justchill.feature.profile.privacy.PrivacyPolicyRoute
import com.emm.justchill.feature.profile.privacy.PrivacyPolicyScreen
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

fun EntryProviderScope<NavKey>.profileEntries(
    bindings: NavHostBindings,
    appVersion: String,
    onLimitClick: (AppNavigator) -> Unit,
    onCategoriesClick: (AppNavigator) -> Unit,
    onAccountsClick: (AppNavigator) -> Unit,
    onSignInClick: (AppNavigator) -> Unit,
) {
    entry<ProfileRoute> {
        ProfileEntry(
            bindings = bindings,
            appVersion = appVersion,
            onLimitClick = onLimitClick,
            onCategoriesClick = onCategoriesClick,
            onAccountsClick = onAccountsClick,
            onSignInClick = onSignInClick,
        )
    }

    cloudCopyEntry(bindings = bindings, onSignInClick = onSignInClick, onCopiesOffer = { nav -> nav.offerCopies() })

    bringCopyEntry(bindings)

    chooseCopyEntry(
        bindings = bindings,
        onSignInClick = onSignInClick,
        onUpdateAppClick = { uriHandler: UriHandler -> bindings.openInBrowser(STORE_PAGE_URL, uriHandler) },
    )

    identityEntry(bindings)

    entry<PrivacyPolicyRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        val backupAvailability: BackupAvailability = koinInject()
        val uriHandler: UriHandler = LocalUriHandler.current
        PrivacyPolicyScreen(
            isCloudBackupAvailable = backupAvailability.isAvailable,
            onBack = { nav.pop() },
            onFullPolicyClick = { bindings.openInBrowser(FULL_POLICY_URL, uriHandler) },
        )
    }
}

@Composable
private fun ProfileEntry(
    bindings: NavHostBindings,
    appVersion: String,
    onLimitClick: (AppNavigator) -> Unit,
    onCategoriesClick: (AppNavigator) -> Unit,
    onAccountsClick: (AppNavigator) -> Unit,
    onSignInClick: (AppNavigator) -> Unit,
) {
    val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
    val vm: ProfileViewModel = koinViewModel()
    val uriHandler: UriHandler = LocalUriHandler.current
    val profileState: ProfileUiState by vm.state.collectAsStateWithLifecycle()
    val onOpen: (ProfileIntent) -> Unit = rememberTapsWhenResumed(vm::onIntent)

    val openSignIn: () -> Unit = rememberSignInDoor(
        onOpen = { onSignInClick(nav) },
        onReturn = { vm.onIntent(ProfileIntent.BackFromSignIn) },
    )

    ScreenVisibilityEffect(vm)

    CloseWhenThePageIsCovered({ vm.onIntent(ProfileIntent.PageCovered) })

    LifecycleResumeEffect(vm) {
        vm.onIntent(ProfileIntent.PageResumed)
        onPauseOrDispose { vm.onIntent(ProfileIntent.PagePaused) }
    }

    EffectsWhenResumed(vm.effect) { effect: ProfileEffect ->
        bindings.handle(effect, vm, onCopiesOffer = { nav.offerCopies() })
    }

    PickedFileEffect(vm, bindings.results.pickedFile)

    ProfileScreen(
        state = profileState,
        appVersion = appVersion,
        onLimitClick = { onLimitClick(nav) },
        onCategoriesClick = { onCategoriesClick(nav) },
        onAccountsClick = { onAccountsClick(nav) },
        onExportClick = { onOpen(ProfileIntent.ExportClicked) },
        onCopyExportClick = {
            vm.onIntent(ProfileIntent.DialogDismissed)
            if (bindings.platform.supportsBackup) vm.onIntent(ProfileIntent.ExportRequested)
        },
        onCsvExportClick = { vm.onIntent(ProfileIntent.CsvExportRequested) },
        onCsvFailureShow = { vm.onIntent(ProfileIntent.CsvFailureShown) },
        onBringCopyClick = {
            if (profileState.isCloudBackupAvailable) {
                nav.push(BringCopyRoute)
            } else {
                onOpen(ProfileIntent.BringCopyClicked)
            }
        },
        onChooseAnotherFile = { vm.onIntent(ProfileIntent.BringCopyClicked) },
        onSaveFirstClick = { vm.onIntent(ProfileIntent.SavePhoneFirstClicked) },
        onReplaceConfirm = { vm.onIntent(ProfileIntent.ReplaceConfirmed) },
        onUpdateAppClick = {
            vm.onIntent(ProfileIntent.DialogDismissed)
            bindings.openInBrowser(STORE_PAGE_URL, uriHandler)
        },
        onDialogDismiss = { vm.onIntent(ProfileIntent.DialogDismissed) },
        onPrivacyClick = {
            if (bindings.platform.supportsPrivacyPolicy) nav.push(PrivacyPolicyRoute)
        },
        onSignInClick = openSignIn,
        onIdentityClick = { nav.push(IdentityRoute) },
        onCloudCopyClick = { nav.push(CloudCopyRoute) },
        onCloudCopyAction = { action: CloudCopyAction ->
            action.run(
                onSignIn = openSignIn,
                onReviewConsent = { onOpen(ProfileIntent.ConsentReviewed) },
                onDecideOnCopies = { nav.offerCopies() },
                onCopy = { vm.onIntent(ProfileIntent.BackUpNow) },
                onReadAgain = { vm.onIntent(ProfileIntent.CloudCopyReadAgain) },
                onOpenIdentity = { nav.push(IdentityRoute) },
            )
        },
        onConsentGive = { vm.onIntent(ProfileIntent.ConsentGiven) },
        onThemeClick = { onOpen(ProfileIntent.ThemeClicked) },
        onThemeChoose = { choice -> vm.onIntent(ProfileIntent.ThemeChosen(choice)) },
        onBack = nav::pop,
    )
}

private fun AppNavigator.offerCopies() {
    push(ChooseCopyRoute(isAfterSignIn = true))
}
