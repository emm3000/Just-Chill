package com.emm.justchill.feature.profile.drive

import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult
import androidx.compose.runtime.LaunchedEffect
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

internal fun EntryProviderScope<NavKey>.driveCopyEntry(bindings: NavHostBindings) {
    entry<DriveCopyRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        val vm: DriveCopyViewModel = koinViewModel()
        val state: DriveCopyUiState by vm.state.collectAsStateWithLifecycle()
        val google: ManagedActivityResultLauncher<IntentSenderRequest, ActivityResult> =
            rememberLauncherForActivityResult(StartIntentSenderForResult()) {
                vm.onIntent(DriveCopyIntent.GoogleClosed)
            }

        LaunchedEffect(vm) { vm.onIntent(DriveCopyIntent.ScreenShown) }

        EffectsWhenResumed(vm.effect) { effect: DriveCopyEffect ->
            when (effect) {
                is DriveCopyEffect.OpenGoogle -> google.launch(IntentSenderRequest.Builder(effect.screen).build())

                is DriveCopyEffect.TellGoogleFailed ->
                    bindings.showMessage(googleFailureText(effect.failure), EmmSnackbarTone.Error)

                DriveCopyEffect.TellTurnedOff -> bindings.showMessage(TURNED_OFF, EmmSnackbarTone.Success)

                DriveCopyEffect.TellNoCopies -> bindings.showMessage(NO_COPIES, EmmSnackbarTone.Success)

                DriveCopyEffect.TellCopiesDeleted -> bindings.showMessage(COPIES_DELETED, EmmSnackbarTone.Success)
            }
        }

        DriveCopyScreen(state = state, onBack = { nav.pop() }, onIntent = vm::onIntent)
    }
}
