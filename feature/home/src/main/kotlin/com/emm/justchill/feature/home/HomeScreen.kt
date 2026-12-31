package com.emm.justchill.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.dropUnlessResumed
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.backup.StoppedCopies
import com.emm.justchill.core.ui.atoms.FailedState
import com.emm.justchill.core.ui.atoms.HeaderButton
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.LoadingState
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.navigation.BottomBarSpace
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.feature.home.components.EmptyLedgerPage
import com.emm.justchill.feature.home.components.MonthPage
import com.emm.justchill.feature.home.components.MonthSheet
import com.emm.justchill.feature.home.components.StoppedCopiesLine
import com.emm.justchill.feature.home.components.itemIndexOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

@Composable
internal fun HomeScreen(
    state: HomeUiState,
    onIntent: (HomeIntent) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTransaction: (TransactionId) -> Unit,
    onOpenLimitPad: () -> Unit,
    onBringCopy: () -> Unit,
    onOpenDriveCopy: () -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberListPlaceOf(state.placeKey),
) {
    val onRetry: () -> Unit = { onIntent(HomeIntent.RetryClicked) }

    val scope: CoroutineScope = rememberCoroutineScope()

    BackHandler(enabled = state.isMonthClosed) { onIntent(HomeIntent.ClosedMonthLeft) }

    Column(modifier = modifier.fillMaxSize().background(LocalEmmColors.current.bg)) {
        ScreenHeader(
            title = state.month.pageTitle(state.currentMonth),
            titleAction = LabeledAction(
                label = "Cambiar de mes",
                onClick = dropUnlessResumed { onIntent(HomeIntent.MonthTitleClicked) },
            ).takeIf { state.canPickMonth },
            actions = {
                HeaderButton(icon = Icons.Rounded.Search, contentDescription = "Buscar", onClick = onOpenSearch)
                HeaderButton(icon = Icons.Rounded.Settings, contentDescription = "Ajustes", onClick = onOpenSettings)
            },
        )
        state.stoppedCopies?.let { reason: StoppedCopies ->
            StoppedCopiesLine(reason = reason, onOpenDriveCopy = onOpenDriveCopy)
        }
        when (val page: HomePage = state.page) {
            is HomePage.Answered -> MonthPage(
                page = page,
                listState = listState,
                hasFailedRead = state.hasFailedRead,
                onRetry = onRetry,
                onOpenTransaction = onOpenTransaction,
                onSetLimit = onOpenLimitPad,
                onDeclineLimit = { onIntent(HomeIntent.LimitOfferDeclined) },
            )

            is HomePage.EmptyLedger -> EmptyLedgerPage(
                hasFailedRead = state.hasFailedRead,
                onRetry = onRetry,
                onBringCopy = onBringCopy,
                modifier = Modifier.padding(bottom = BottomBarSpace),
            )

            HomePage.Loading -> LoadingState(modifier = Modifier.padding(bottom = BottomBarSpace))

            HomePage.Unreadable -> FailedState(
                title = "No pudimos leer tus movimientos",
                onRetry = onRetry,
                modifier = Modifier.padding(bottom = BottomBarSpace),
            )
        }
    }

    if (state.isMonthSheetOpen) {
        MonthSheet(
            state = state,
            onIntent = onIntent,
            onPickDay = { day: LocalDate ->
                val days: List<MonthDayUi> = (state.page as? HomePage.Answered)?.days.orEmpty()
                onIntent(HomeIntent.DayPicked(day))
                scope.launch { listState.scrollToItem(days.itemIndexOf(day)) }
            },
        )
    }
}

@Composable
internal fun rememberListPlaceOf(placeKey: String): LazyListState = key(placeKey) { rememberLazyListState() }
