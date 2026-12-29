package com.emm.justchill.feature.home.limitpad

import com.emm.justchill.core.domain.limit.MonthlyLimitRepository
import com.emm.justchill.core.domain.limit.RemoveMonthlyLimitUseCase
import com.emm.justchill.core.domain.limit.SetMonthlyLimitUseCase
import com.emm.justchill.core.domain.report.MonthByDay
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.MonthLedger
import com.emm.justchill.core.domain.transaction.MonthLedgerRepository
import com.emm.justchill.core.presentation.amount.KeypadKey
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.core.presentation.amount.toTypedAmount
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import com.emm.justchill.feature.home.ReadFailure
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

class LimitPadViewModel(
    private val monthlyLimitRepository: MonthlyLimitRepository,
    private val monthLedgerRepository: MonthLedgerRepository,
    private val todayFlow: TodayFlow,
    private val setMonthlyLimit: SetMonthlyLimitUseCase,
    private val removeMonthlyLimit: RemoveMonthlyLimitUseCase,
) : MviViewModel<LimitPadUiState, LimitPadIntent, LimitPadEffect>(LimitPadUiState()) {

    private val limitRead = RestartableRead(::readLimit)

    override fun onIntent(intent: LimitPadIntent) {
        when (intent) {
            LimitPadIntent.ScreenShown, LimitPadIntent.RetryClicked -> limitRead.restartIfStopped()
            is LimitPadIntent.KeyPressed -> if (!currentState.isSaving) updateState { typing(intent.key) }
            LimitPadIntent.UseLimitClicked -> save(LimitChange.Set) { setMonthlyLimit(currentState.typed.money) }
            LimitPadIntent.RemoveLimitClicked -> save(LimitChange.Remove) { removeMonthlyLimit() }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun readLimit(): Job {
        updateState { copy(read = read.beingRetried()) }
        return todayFlow()
            .map(YearMonth::of)
            .distinctUntilChanged()
            .flatMapLatest(::observeLimitOn)
            .onEach { answered: LimitRead.Answered -> updateState { answeredWith(answered) } }
            .launchSafeIn(
                onError = { _: DomainException ->
                    updateState { copy(read = read.afterFailure()) }
                    null
                },
            )
    }

    private fun observeLimitOn(month: YearMonth): Flow<LimitRead.Answered> =
        combine(monthlyLimitRepository.inForceIn(month), monthLedgerRepository.observe(month)) {
                limit: Money?,
                ledger: MonthLedger,
            ->
            LimitRead.Answered(month = month, limit = limit, spentMonthBefore = ledger.spentIn(month.previous()))
        }

    private fun save(change: LimitChange, write: suspend () -> Unit) {
        if (currentState.isSaving) return

        updateState { copy(attempt = LimitAttempt.Running(change), attemptCount = attemptCount + 1) }
        launchSafe(
            onError = { failure: DomainException ->
                updateState { copy(attempt = failure.endOf(change)) }
                null
            },
        ) {
            write()
            sendEffect(LimitPadEffect.NavigateBack)
        }
    }
}

private fun LimitPadUiState.typing(key: KeypadKey): LimitPadUiState {
    val next: TypedAmount = typed.after(key)
    return copy(typed = next, attempt = if (next.money == Money.Zero) attempt else LimitAttempt.None)
}

private fun LimitPadUiState.answeredWith(answered: LimitRead.Answered): LimitPadUiState = when (read) {
    is LimitRead.Answered -> copy(read = if (isSaving) answered.copy(limit = read.limit) else answered)

    LimitRead.Reading, is LimitRead.Unreadable ->
        copy(read = answered, typed = answered.limit?.toTypedAmount() ?: TypedAmount())
}

private fun LimitRead.beingRetried(): LimitRead = when (this) {
    is LimitRead.Unreadable -> LimitRead.Unreadable(ReadFailure(isRetrying = true))
    LimitRead.Reading, is LimitRead.Answered -> this
}

private fun LimitRead.afterFailure(): LimitRead = when (this) {
    is LimitRead.Answered -> this
    LimitRead.Reading, is LimitRead.Unreadable -> LimitRead.Unreadable(ReadFailure())
}

private fun DomainException.endOf(change: LimitChange): LimitAttempt = when (this) {
    is DomainException.ValidationError -> LimitAttempt.Refused

    is DomainException.NotFound,
    is DomainException.UndoRefused,
    is DomainException.DatabaseError,
    is DomainException.DatabaseReadError,
    is DomainException.Unauthorized,
    is DomainException.Busy,
    is DomainException.NetworkUnavailable,
    is DomainException.RemoteRejected,
    is DomainException.BackupsNotErased,
    is DomainException.IdentityNotDeleted,
    is DomainException.Unknown,
    is DomainException.SerializationError,
    -> LimitAttempt.Failed(change)
}

private fun MonthLedger.spentIn(month: YearMonth): Money = when (this) {
    MonthLedger.Empty -> Money.Zero
    is MonthLedger.Noted -> MonthByDay(month, monthAndMonthBefore).spend
}
