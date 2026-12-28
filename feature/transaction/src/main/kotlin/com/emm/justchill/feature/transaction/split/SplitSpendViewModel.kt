package com.emm.justchill.feature.transaction.split

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.PersonBalance
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.split.PersonShare
import com.emm.justchill.core.domain.split.SpendSplit
import com.emm.justchill.core.domain.split.SplitPerson
import com.emm.justchill.core.domain.split.SplitSpendUseCase
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.presentation.error.toUserMessage
import com.emm.justchill.core.presentation.format.centsToMoney
import com.emm.justchill.core.presentation.mvi.MviViewModel
import kotlinx.coroutines.flow.first

class SplitSpendViewModel(
    private val transactionId: String,
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
    private val loanRepository: LoanRepository,
    private val splitSpend: SplitSpendUseCase,
    private val todayFlow: TodayFlow,
) : MviViewModel<SplitSpendUiState, SplitSpendIntent, SplitSpendEffect>(
    SplitSpendUiState(today = todayFlow.today()),
) {

    init {
        launchSafe(onError = ::showFailure) { loadSpend() }
        launchSafe(onError = ::showFailure) {
            val known: List<PersonBalance> = loanRepository.balancesByPerson().first()
            updateState { copy(knownPeople = known) }
        }
    }

    override fun onIntent(intent: SplitSpendIntent) {
        updateState { copy(today = todayFlow.today()) }
        when (intent) {
            is SplitSpendIntent.OnNameChange -> updateState { copy(typedName = intent.value, nameError = null) }
            SplitSpendIntent.OnPersonAdd -> addPerson(currentState.typedName)
            is SplitSpendIntent.OnKnownPersonAdd -> addPerson(intent.name)
            is SplitSpendIntent.OnPersonRemove -> changePeople { filterNot { it.name == intent.name } }
            is SplitSpendIntent.OnShareClick -> updateState { copy(personWithOpenShare = intent.name) }
            is SplitSpendIntent.OnShareChange -> changeOpenShare(centsToMoney(intent.digits))
            SplitSpendIntent.OnShareDismiss -> updateState { copy(personWithOpenShare = null) }
            SplitSpendIntent.OnEqualShares -> changePeople { map { it.copy(customShare = null) } }
            SplitSpendIntent.OnConfirm -> confirm()
        }
    }

    private suspend fun loadSpend() {
        val spend: Transaction? = transactionRepository.find(TransactionId(transactionId))
        if (spend == null) {
            sendEffect(SplitSpendEffect.SpendGone)
            return
        }
        val category: Category? = categoryRepository.all().first().find { it.categoryId == spend.categoryId }
        updateState { copy(spend = spend, categoryName = category?.name) }
    }

    private fun addPerson(name: String) {
        when {
            name.isBlank() -> Unit

            currentState.takesPart(name) ->
                updateState { copy(nameError = ValidationCode.SplitPersonRepeated.toUserMessage()) }

            else -> {
                changePeople { plus(SplitPerson(name.trim())) }
                updateState { copy(typedName = "", nameError = null) }
            }
        }
    }

    private fun changeOpenShare(share: Money) {
        val open: PersonShare = currentState.openShare ?: return
        if (open.amount == share) return
        changePeople {
            map { person -> if (person.name == open.personName) person.copy(customShare = share) else person }
        }
    }

    private fun changePeople(change: List<SplitPerson>.() -> List<SplitPerson>) {
        updateState { copy(people = people.change(), failure = null) }
    }

    private fun confirm() {
        val split: SpendSplit = currentState.split ?: return
        if (!currentState.canConfirm) return
        updateState { copy(isSaving = true, failure = null) }
        launchSafe(onError = ::showFailure) {
            splitSpend(split)
            sendEffect(SplitSpendEffect.SplitDone(ownShare = split.ownShare, loanCount = split.people.size))
        }
    }

    private fun showFailure(error: DomainException): SplitSpendEffect? {
        updateState { copy(isSaving = false, failure = error.toUserMessage()) }
        if (error is DomainException.NotFound) return SplitSpendEffect.SpendGone

        val code: ValidationCode? = (error as? DomainException.ValidationError)?.code
        if (code == ValidationCode.SpendChangedMeanwhile) launchSafe(onError = ::showFailure) { loadSpend() }
        return null
    }
}
