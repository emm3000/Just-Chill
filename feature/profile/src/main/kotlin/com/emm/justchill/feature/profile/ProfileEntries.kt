package com.emm.justchill.feature.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.feature.profile.drive.DriveCopyRoute
import com.emm.justchill.feature.profile.drive.driveCopyEntry
import com.emm.justchill.feature.profile.privacy.FULL_POLICY_URL
import com.emm.justchill.feature.profile.privacy.PrivacyPolicyRoute
import com.emm.justchill.feature.profile.privacy.PrivacyPolicyScreen
import org.koin.compose.viewmodel.koinViewModel

fun EntryProviderScope<NavKey>.profileEntries(
    bindings: NavHostBindings,
    appVersion: String,
    onLimitClick: (AppNavigator) -> Unit,
    onCategoriesClick: (AppNavigator) -> Unit,
    onAccountsClick: (AppNavigator) -> Unit,
) {
    entry<ProfileRoute> {
        ProfileEntry(
            bindings = bindings,
            appVersion = appVersion,
            onLimitClick = onLimitClick,
            onCategoriesClick = onCategoriesClick,
            onAccountsClick = onAccountsClick,
        )
    }

    bringCopyEntry(bindings)

    driveCopyEntry(bindings)

    entry<PrivacyPolicyRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        val uriHandler: UriHandler = LocalUriHandler.current
        PrivacyPolicyScreen(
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
) {
    val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
    val vm: ProfileViewModel = koinViewModel()
    val profileState: ProfileUiState by vm.state.collectAsStateWithLifecycle()

    ScreenVisibilityEffect { isShown: Boolean -> vm.onIntent(ProfileIntent.ScreenVisibilityChanged(isShown)) }

    EffectsWhenResumed(vm.effect) { effect: ProfileEffect ->
        bindings.handle(effect, vm)
    }

    ProfileScreen(
        state = profileState,
        appVersion = appVersion,
        onLimitClick = { onLimitClick(nav) },
        onCategoriesClick = { onCategoriesClick(nav) },
        onAccountsClick = { onAccountsClick(nav) },
        onExportClick = dropUnlessResumed { vm.onIntent(ProfileIntent.ExportClicked) },
        onCopyExportClick = {
            vm.onIntent(ProfileIntent.DialogDismissed)
            vm.onIntent(ProfileIntent.ExportRequested)
        },
        onCsvExportClick = { vm.onIntent(ProfileIntent.CsvExportRequested) },
        onCsvFailureShow = { vm.onIntent(ProfileIntent.CsvFailureShown) },
        onDriveCopyClick = { nav.push(DriveCopyRoute) },
        onBringCopyClick = { nav.push(BringCopyRoute) },
        onDialogDismiss = { vm.onIntent(ProfileIntent.DialogDismissed) },
        onPrivacyClick = { nav.push(PrivacyPolicyRoute) },
        onThemeClick = dropUnlessResumed { vm.onIntent(ProfileIntent.ThemeClicked) },
        onThemeChoose = { choice -> vm.onIntent(ProfileIntent.ThemeChosen(choice)) },
        onBack = nav::pop,
    )
}
