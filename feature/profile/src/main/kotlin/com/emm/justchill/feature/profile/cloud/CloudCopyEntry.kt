package com.emm.justchill.feature.profile.cloud

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.feature.profile.identity.IdentityRoute
import org.koin.compose.viewmodel.koinViewModel

internal fun EntryProviderScope<NavKey>.cloudCopyEntry(
    bindings: NavHostBindings,
    onSignInClick: (AppNavigator) -> Unit,
    onCopiesOffer: (AppNavigator) -> Unit,
) {
    entry<CloudCopyRoute> {
        val nav: AppNavigator = rememberAppNavigator(bindings.tabStacks)
        val vm: CloudCopyViewModel = koinViewModel()
        val state: CloudCopyUiState by vm.state.collectAsStateWithLifecycle()
        // Up here because the click is picked in a plain lambda, where no composable can be called.
        val onReviewConsent: () -> Unit = dropUnlessResumed { vm.onIntent(CloudCopyIntent.ConsentReviewed) }
        val openSignIn: () -> Unit = rememberSignInDoor(
            onOpen = { onSignInClick(nav) },
            onReturn = { vm.onIntent(CloudCopyIntent.BackFromSignIn) },
        )

        LifecycleResumeEffect(vm) {
            vm.onIntent(CloudCopyIntent.PageResumed)
            onPauseOrDispose { vm.onIntent(CloudCopyIntent.PagePaused) }
        }

        EffectsWhenResumed(vm.effect) { effect: CloudCopyEffect ->
            when (effect) {
                CloudCopyEffect.OfferCopies -> onCopiesOffer(nav)
            }
        }

        CloudCopyScreen(
            state = state,
            onBack = { nav.pop() },
            onAction = { action: CloudCopyAction ->
                action.run(
                    onSignIn = openSignIn,
                    onReviewConsent = onReviewConsent,
                    onDecideOnCopies = { onCopiesOffer(nav) },
                    onCopy = { vm.onIntent(CloudCopyIntent.CopyClicked) },
                    onReadAgain = { vm.onIntent(CloudCopyIntent.ReadAgainClicked) },
                    onOpenIdentity = { nav.push(IdentityRoute) },
                )
            },
            onConsentGive = { vm.onIntent(CloudCopyIntent.ConsentGiven) },
            onConsentPostpone = { vm.onIntent(CloudCopyIntent.ConsentPostponed) },
        )
    }
}
