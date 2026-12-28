package com.emm.justchill.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.presentation.format.monthLabel
import com.emm.justchill.core.ui.atoms.FailedState
import com.emm.justchill.core.ui.atoms.HeaderButton
import com.emm.justchill.core.ui.atoms.LoadingState
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.feature.home.components.EmptyLedgerPage
import com.emm.justchill.feature.home.components.MonthPage

@Composable
internal fun HomeScreen(
    state: HomeUiState,
    onIntent: (HomeIntent) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTransaction: (TransactionId) -> Unit,
    onBringCopy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val failure: ReadFailure? = state.failure
    val onRetry: () -> Unit = { onIntent(HomeIntent.RetryClicked) }

    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        ScreenHeader(
            title = state.month.monthLabel(),
            actions = {
                HeaderButton(icon = Icons.Rounded.Settings, contentDescription = "Ajustes", onClick = onOpenSettings)
            },
        )
        when (val page: HomePage? = state.page) {
            is HomePage.Answered -> MonthPage(
                page = page,
                failure = failure,
                onRetry = onRetry,
                onOpenTransaction = onOpenTransaction,
            )

            is HomePage.EmptyLedger -> EmptyLedgerPage(failure = failure, onRetry = onRetry, onBringCopy = onBringCopy)

            null -> UnreadPage(failure = failure, onRetry = onRetry)
        }
    }
}

@Composable
private fun UnreadPage(failure: ReadFailure?, onRetry: () -> Unit) {
    if (failure == null) {
        LoadingState()
        return
    }

    FailedState(title = "No pudimos leer tus movimientos", isRetrying = failure.isRetrying, onRetry = onRetry)
}
