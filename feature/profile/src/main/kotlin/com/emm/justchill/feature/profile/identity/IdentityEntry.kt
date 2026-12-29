package com.emm.justchill.feature.profile.identity

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import org.koin.compose.viewmodel.koinViewModel

internal fun EntryProviderScope<NavKey>.identityEntry(bindings: NavHostBindings) {
    entry<IdentityRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        val vm: IdentityViewModel = koinViewModel()
        val state: IdentityUiState by vm.state.collectAsStateWithLifecycle()

        EffectsWhenResumed(vm.effect) { effect: IdentityEffect ->
            when (effect) {
                is IdentityEffect.Tell -> bindings.tell(effect.notice, state.isCloudBackupAvailable)

                is IdentityEffect.Leave -> {
                    nav.pop()
                    effect.notice?.let { notice: IdentityNotice -> bindings.tell(notice, state.isCloudBackupAvailable) }
                }
            }
        }

        IdentityScreen(state = state, onBack = { nav.pop() }, onIntent = vm::onIntent)
    }
}

private fun NavHostBindings.tell(notice: IdentityNotice, isCloudBackupAvailable: Boolean) {
    val tone: EmmSnackbarTone = when (notice) {
        IdentityNotice.SessionClosed,
        IdentityNotice.SessionClosedLocallyOnly,
        IdentityNotice.IdentityDeleted,
        -> EmmSnackbarTone.Success

        is IdentityNotice.NotDone -> EmmSnackbarTone.Error
    }
    showMessage(notice.toText(isCloudBackupAvailable), tone)
}
