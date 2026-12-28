package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.presentation.date.DateShortcut
import com.emm.justchill.core.presentation.date.dateShortcutsOf
import com.emm.justchill.core.presentation.format.centsToSoles
import com.emm.justchill.core.presentation.format.moneyCentsString
import com.emm.justchill.core.presentation.format.relativeDayLabel
import com.emm.justchill.core.presentation.mvi.UiState
import com.emm.justchill.core.presentation.transaction.Catalog
import com.emm.justchill.core.presentation.transaction.categoriesOf
import com.emm.justchill.feature.transaction.split.SplitOffer
import kotlinx.datetime.LocalDate

data class EditTransactionUiState(
    val date: LocalDate,
    val today: LocalDate,
    val original: Transaction? = null,
    val amount: String = "",
    val description: String = "",
    val transactionType: TransactionType = TransactionType.Spend,
    val catalog: Catalog = Catalog.Loading,
    val accountId: AccountId? = null,
    val categoryId: CategoryId? = null,
    val extraCategories: List<SelectableCategory> = emptyList(),
    val frequentCategoryIds: List<String> = emptyList(),
    val openSheet: TransactionSheet? = null,
    val isNoteFocused: Boolean = false,
    val showDeleteDialog: Boolean = false,
) : UiState {
    val dateLabel: String get() = relativeDayLabel(date, today)

    val accounts: List<Account> get() = catalog.accounts

    val categories: List<SelectableCategory>
        get() = catalog.categoriesOf(transactionType.categoryType, extras = extraCategories)

    val note: String get() = description

    val dateShortcuts: List<DateShortcut> get() = dateShortcutsOf(today)

    val frequentCategories: List<SelectableCategory> get() = frequentSectionOf(categories, frequentCategoryIds)

    val otherCategories: List<SelectableCategory> get() = otherSectionOf(categories, frequentCategories)

    fun categoriesMatching(query: String): List<SelectableCategory> = categories.matching(query)

    val accountSelected: Account? get() = accounts.find { it.accountId == accountId }

    val categorySelected: SelectableCategory?
        get() = categories.find { it.categoryId == categoryId }
            ?: categories.find { it.categoryId == original?.categoryId }

    val missingField: MissingField? get() = when {
        centsToSoles(amount) <= 0.0 -> MissingField.Amount
        accountSelected == null -> MissingField.Account
        else -> null
    }

    val isEnabled: Boolean get() = hasEdits && missingField == null

    val splitOffer: SplitOffer
        get() = when {
            catalog is Catalog.Loading || original?.type != TransactionType.Spend -> SplitOffer.None
            hasEdits -> SplitOffer.AfterSaving
            else -> SplitOffer.Ready
        }

    private val hasEdits: Boolean
        get() {
            val stored: Transaction = original ?: return false
            return amount != moneyCentsString(stored.amount) ||
                description != stored.description ||
                date != stored.occurredAt.date ||
                transactionType != stored.type ||
                accountSelected?.accountId != stored.accountId ||
                categoryEdited(stored.categoryId)
        }

    private fun categoryEdited(storedId: CategoryId?): Boolean = when {
        storedId == null -> categorySelected != null
        categories.none { it.categoryId == storedId } -> false
        else -> categorySelected?.categoryId != storedId
    }
}
