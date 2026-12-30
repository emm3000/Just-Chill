package com.emm.justchill.feature.transaction.split

import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.loan.PersonBalanceRepository
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.split.SplitSpendUseCase
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.RestartableRead
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach

class SplitSpendViewModel(
    transactionId: String,
    private val transactionRepository: TransactionRepository,
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
    private val personBalanceRepository: PersonBalanceRepository,
    private val splitSpend: SplitSpendUseCase,
) : MviViewModel<SplitSpendUiState, SplitSpendIntent, SplitSpendEffect>(SplitSpendUiState()) {

    private val spendId: TransactionId = TransactionId(transactionId)
    private val spendRead: RestartableRead = RestartableRead(::readSpend)

    override fun onIntent(intent: SplitSpendIntent) {
        if (currentState.splitting != null) spendRead.restartIfStopped()
        when (intent) {
            is SplitSpendIntent.NameTyped -> updateState { withSplitting { after(intent) } }

            is SplitSpendIntent.SplitEdit -> updateState {
                withSplitting { if (saving.isLocked) this else after(intent) }
            }

            SplitSpendIntent.SaveClicked -> saveSplit()

            SplitSpendIntent.RetryClicked -> retryReading()

            is SplitSpendIntent.BackClicked -> leaveOrAsk(intent.typedName)

            SplitSpendIntent.LeaveConfirmed -> leave()

            SplitSpendIntent.LeaveDismissed -> updateState { withSplitting { copy(isAskingToLeave = false) } }
        }
    }

    private fun readSpend(): Job = combine(
        transactionRepository.observe(spendId),
        accountRepository.all(),
        categoryRepository.all(),
        personBalanceRepository.balancesInBothDirections(),
        ::ReadSpend,
    )
        .onEach { read: ReadSpend -> showPage(currentState.page.afterReading(read)) }
        .launchSafeIn(
            onError = {
                showPage(currentState.page.afterFailedRead())
                null
            },
        )

    private fun showPage(page: SplitSpendPage) {
        val isLeaving: Boolean = page == SplitSpendPage.Gone && currentState.page != SplitSpendPage.Gone
        updateState { copy(page = page) }
        if (isLeaving) sendEffect(SplitSpendEffect.SpendGone)
    }

    private fun retryReading() {
        if (currentState.page != SplitSpendPage.Unreadable) return
        updateState { copy(page = SplitSpendPage.Loading) }
        spendRead.restartIfStopped()
    }

    private fun saveSplit() {
        val page: SplitSpendPage.Splitting = currentState.splitting ?: return
        if (!page.canSave || page.isAskingToLeave) return
        updateState { withSplitting { copy(saving = saving.started()) } }
        launchSafe(onError = ::tellFailure) {
            splitSpend(page.split)
            updateState { withSplitting { copy(saving = saving.saved()) } }
            sendEffect(SplitSpendEffect.SplitSaved(original = page.spend.amount, lent = page.lent))
        }
    }

    private fun leaveOrAsk(typedName: String) {
        val page: SplitSpendPage.Splitting? = currentState.splitting
        when {
            page?.saving?.isLocked == true -> Unit
            page?.losesSomething(typedName) == true -> updateState { withSplitting { copy(isAskingToLeave = true) } }
            else -> sendEffect(SplitSpendEffect.NavigateBack)
        }
    }

    private fun leave() {
        if (currentState.splitting?.isAskingToLeave != true) return
        updateState { withSplitting { copy(isAskingToLeave = false) } }
        sendEffect(SplitSpendEffect.NavigateBack)
    }

    private fun tellFailure(error: DomainException): SplitSpendEffect? {
        if (error is DomainException.NotFound) {
            showPage(SplitSpendPage.Gone)
            return null
        }
        updateState { withSplitting { copy(saving = saving.after(error)) } }
        readAgain()
        return null
    }

    private fun readAgain() {
        spendRead.stop()
        spendRead.restartIfStopped()
    }
}

private fun SplitSaving.after(error: DomainException): SplitSaving =
    if (error is DomainException.ValidationError) refusedWith(error.code) else failed()
