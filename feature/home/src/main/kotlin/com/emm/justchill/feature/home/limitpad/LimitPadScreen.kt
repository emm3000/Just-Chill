package com.emm.justchill.feature.home.limitpad

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.atoms.FailedState
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.LoadingState
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.feature.home.limitpad.components.LimitPadBody

@Composable
internal fun LimitPadScreen(
    state: LimitPadUiState,
    onIntent: (LimitPadIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        ScreenHeader(title = null, exit = HeaderExit.Back(onBack))
        when (val read: LimitRead = state.read) {
            LimitRead.Reading -> LoadingState()

            is LimitRead.Unreadable -> FailedState(
                title = "No pudimos leer tu límite",
                isRetrying = read.failure.isRetrying,
                onRetry = { onIntent(LimitPadIntent.RetryClicked) },
            )

            is LimitRead.Answered -> LimitPadBody(
                read = read,
                state = state,
                onIntent = onIntent,
                onKeepWithoutLimit = onBack,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
