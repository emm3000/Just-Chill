package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryOrder
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.account.AccountSuggestion
import com.emm.justchill.core.presentation.account.suggestionsMissingFrom
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.presentation.category.toSelectable
import com.emm.justchill.core.presentation.format.relativeDayLabel
import com.emm.justchill.core.presentation.mvi.UiState
import com.emm.justchill.feature.transaction.NewCategoryRequest
import com.emm.justchill.feature.transaction.matching
import com.emm.justchill.feature.transaction.requestNewCategory
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

data class AddTransactionUiState(
    val today: LocalDate,
    val date: LocalDate? = null,
    val typed: TypedAmount = TypedAmount(),
    val note: String = "",
    val typedNote: String? = null,
    val transactionType: TransactionType = TransactionType.Spend,
    val accountId: AccountId? = null,
    val catalog: PadCatalog = PadCatalog.Loading,
    val attempt: SaveAttempt = SaveAttempt.None,
    val attemptCount: Int = 0,
    val movementId: TransactionId? = null,
    val requestedType: TransactionType? = null,
    val isPreselectConsumed: Boolean = false,
    val openSheet: AddTransactionSheet? = null,
    val takenBackTime: LocalTime? = null,
    val accountAdd: AccountAdd = AccountAdd(),
    val isOnScreen: Boolean = false,
) : UiState {

    private val loaded: PadCatalog.Loaded? get() = catalog as? PadCatalog.Loaded

    val dateLabel: String get() = date?.let { relativeDayLabel(it, today) } ?: "Hoy"

    val pickerDate: LocalDate get() = date ?: today

    val noteBeingTyped: String get() = typedNote ?: note

    val accounts: List<Account> get() = loaded?.accounts.orEmpty()

    val accountSuggestions: List<AccountSuggestion> get() = suggestionsMissingFrom(accounts)

    val hasNoAccounts: Boolean get() = loaded?.accounts?.isEmpty() == true

    val accountSelected: Account?
        get() = accounts.find { it.accountId == accountId }
            ?: accounts.find { it.accountId == loaded?.lastUsedAccountId }
            ?: accounts.firstOrNull()

    private val categoryOrder: CategoryOrder? get() = loaded?.categoryOrders?.get(transactionType.categoryType)

    val categories: List<SelectableCategory>
        get() = categoryOrder?.categories.orEmpty().map(Category::toSelectable)

    fun chips(chipCount: Int): List<SelectableCategory> =
        categoryOrder?.chips(chipCount).orEmpty().map(Category::toSelectable)

    fun categoriesMatching(query: String): List<SelectableCategory> = categories.matching(query)

    fun newCategoryFor(query: String): NewCategoryRequest = requestNewCategory(
        query = query,
        type = transactionType.categoryType,
        categoriesOfItsType = categories,
        amountToSave = typed.money.takeIf { hasAmount },
    )

    val hasAmount: Boolean get() = typed.money != Money.Zero

    val isSaved: Boolean get() = attempt is SaveAttempt.Done

    val isSaving: Boolean get() = attempt is SaveAttempt.Running || attempt is SaveAttempt.Done

    val isAskedForAnotherTooSoon: Boolean get() = attempt == SaveAttempt.AlreadyNoted(canNoteAnother = false)

    val isWaitingUnderItsWords: Boolean
        get() = isOnScreen && isAskedForAnotherTooSoon && openSheet == null && catalog is PadCatalog.Loaded

    val prompt: PadPrompt
        get() = when {
            !hasAmount -> if (attempt.lacks(MissingField.Amount)) PadPrompt.AmountMissing else PadPrompt.AskAmount
            hasNoAccounts && attempt.lacks(MissingField.Account) -> PadPrompt.AccountMissing
            attempt is SaveAttempt.Failed -> PadPrompt.SaveFailed
            attempt is SaveAttempt.AlreadyNoted -> PadPrompt.AlreadyNoted
            takenBackTime != null -> PadPrompt.AskCategoryAgain
            else -> PadPrompt.AskCategory
        }
}

private fun SaveAttempt.lacks(field: MissingField): Boolean = this == SaveAttempt.Refused(field)
