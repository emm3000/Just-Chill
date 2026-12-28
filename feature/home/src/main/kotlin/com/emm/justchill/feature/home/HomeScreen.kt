package com.emm.justchill.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.presentation.format.monthLabel
import com.emm.justchill.core.ui.atoms.FailedState
import com.emm.justchill.core.ui.atoms.HeaderButton
import com.emm.justchill.core.ui.atoms.LoadingState
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.feature.home.components.MonthAnswerPage

@Composable
internal fun HomeScreen(
    state: HomeUiState,
    onIntent: (HomeIntent) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val answer: MonthAnswer? = state.answer
    val onRetry: () -> Unit = { onIntent(HomeIntent.RetryClicked) }

    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        ScreenHeader(
            title = state.month.monthLabel(),
            actions = {
                HeaderButton(icon = Icons.Rounded.Settings, contentDescription = "Ajustes", onClick = onOpenSettings)
            },
        )
        when {
            answer != null -> MonthAnswerPage(
                answer = answer,
                isOutdated = state.hasReadFailed,
                isRetrying = state.isRetrying,
                onRetry = onRetry,
            )

            state.hasReadFailed -> FailedState(
                title = "No pudimos leer tus movimientos",
                isRetrying = state.isRetrying,
                onRetry = onRetry,
            )

            else -> LoadingState()
        }
    }
}
