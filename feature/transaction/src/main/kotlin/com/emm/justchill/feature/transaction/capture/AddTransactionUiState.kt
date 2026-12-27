package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.FrequentCombo
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.presentation.date.DateShortcut
import com.emm.justchill.core.presentation.date.dateShortcutsOf
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.core.presentation.format.centsToSoles
import com.emm.justchill.core.presentation.format.monthLabel
import com.emm.justchill.core.presentation.format.relativeDayLabel
import com.emm.justchill.core.presentation.mvi.UiState
import com.emm.justchill.core.presentation.transaction.Catalog
import com.emm.justchill.core.presentation.transaction.categoriesOf
import kotlinx.datetime.LocalDate

data class MonthSpend(val month: YearMonth, val total: Money)

data class FrequentUsage(
    val loadedFor: TransactionType,
    val categoryIds: List<String>,
    val combos: List<FrequentCombo> = emptyList(),
)

data class AddTransactionUiState(
    val today: LocalDate,
    val date: LocalDate? = null,
    val amount: String = "",
    val description: String = "",
    val transactionType: TransactionType = TransactionType.Spend,
    val isSaving: Boolean = false,
    val savedMonth: YearMonth? = null,
    val catalog: Catalog = Catalog.Loading,
    val lastUsedAccountId: AccountId? = null,
    val accountId: AccountId? = null,
    val categoryId: CategoryId? = null,
    val extraCategories: List<SelectableCategory> = emptyList(),
    val frequentUsage: FrequentUsage? = null,
    val preselectConsumed: Boolean = false,
    val openSheet: TransactionSheet? = null,
    val isNoteFocused: Boolean = false,
    val monthSpend: MonthSpend = MonthSpend(YearMonth.of(today), Money.Zero),
) : UiState {

    val monthSpendLabel: String get() = "Gastado en ${monthSpend.month.monthLabel().lowercase()}"

    val monthSpendAmount: String get() = monthSpend.total.balanceFormatted()

    val dateLabel: String get() = date?.let { relativeDayLabel(it, today) } ?: "Hoy"

    val pickerDate: LocalDate get() = date ?: today

    val dateShortcuts: List<DateShortcut> get() = dateShortcutsOf(today)

    val accounts: List<Account> get() = catalog.accounts

    val hasNoAccounts: Boolean get() = catalog.loaded?.accounts?.isEmpty() == true

    val categories: List<SelectableCategory>
        get() = catalog.categoriesOf(transactionType.categoryType, extras = extraCategories)

    val accountSelected: Account?
        get() = accounts.find { it.accountId == accountId }
            ?: rankedCombo?.let { ranked -> accounts.find { it.accountId == ranked.accountId } }
            ?: accounts.find { it.accountId == lastUsedAccountId }
            ?: accounts.firstOrNull()

    val categorySelected: SelectableCategory?
        get() = categories.find { it.categoryId == categoryId }
            ?: rankedCombo?.let { ranked -> categories.find { it.categoryId == ranked.categoryId } }
            ?: categories.firstOrNull()

    val frequentCategoryIds: List<String> get() = usageForCurrentType?.categoryIds.orEmpty()

    val frequentCategories: List<SelectableCategory> get() = frequentSectionOf(categories, frequentCategoryIds)

    val otherCategories: List<SelectableCategory> get() = otherSectionOf(categories, frequentCategories)

    fun categoriesMatching(query: String): List<SelectableCategory> = categories.matching(query)

    val missingField: MissingField? get() = when {
        centsToSoles(amount) <= 0.0 -> MissingField.Amount
        accountSelected == null -> MissingField.Account
        else -> null
    }

    val isSaveEnabled: Boolean get() = !isSaving && missingField == null

    private val usageForCurrentType: FrequentUsage? get() = frequentUsage?.takeIf { it.loadedFor == transactionType }

    private val rankedCombo: FrequentCombo?
        get() {
            val candidates: List<SelectableCategory> = categories
            return usageForCurrentType?.combos.orEmpty().firstOrNull { combo: FrequentCombo ->
                accounts.any { it.accountId == combo.accountId } && candidates.any { it.categoryId == combo.categoryId }
            }
        }
}

enum class MissingField { Amount, Account }
