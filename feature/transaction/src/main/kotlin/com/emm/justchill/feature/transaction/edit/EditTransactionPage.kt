package com.emm.justchill.feature.transaction.edit

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.domain.transaction.TransactionUpdate
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.presentation.editor.EditorWrite
import com.emm.justchill.core.presentation.editor.EditorWriting
import com.emm.justchill.feature.transaction.NewCategoryRequest
import com.emm.justchill.feature.transaction.matching
import com.emm.justchill.feature.transaction.requestNewCategory
import com.emm.justchill.feature.transaction.split.SplitOffer
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

sealed interface EditTransactionPage {

    data object Loading : EditTransactionPage

    data class Unreadable(val isRetrying: Boolean) : EditTransactionPage

    data object Gone : EditTransactionPage

    data class Editing(
        val stored: Transaction,
        val accounts: List<Account>,
        val categories: List<SelectableCategory>,
        val edits: MovementEdits = MovementEdits(),
        val typedNote: String? = null,
        val noteRewriteCount: Int = 0,
        val sheet: EditTransactionSheet? = null,
        val writing: EditorWriting<MovementWriteFailure> = EditorWriting(),
        val isStale: Boolean = false,
    ) : EditTransactionPage {

        val type: TransactionType
            get() = when (edits.category) {
                is CategoryEdit.Picked -> edits.category.category.transactionType
                is CategoryEdit.Removed -> edits.category.type
                null -> stored.type
            }

        val amount: Money get() = edits.amount ?: stored.amount

        val date: LocalDate get() = edits.date ?: stored.occurredAt.date

        val note: String get() = edits.note ?: stored.description

        val noteBeingTyped: String get() = typedNote ?: note

        val account: Account? get() = accounts.find { it.accountId == accountId }

        val category: SelectableCategory?
            get() = categories.find { it.categoryId == categoryId } ?: pickedCategory

        private val pickedCategory: SelectableCategory? get() = (edits.category as? CategoryEdit.Picked)?.category

        private val accountId: AccountId get() = edits.accountId ?: stored.accountId

        private val categoryId: CategoryId?
            get() = if (edits.category == null) stored.categoryId else pickedCategory?.categoryId

        val edited: TransactionUpdate
            get() = TransactionUpdate(
                type = type,
                amount = amount,
                description = note,
                accountId = accountId,
                categoryId = categoryId,
                occurredAt = LocalDateTime(date, stored.occurredAt.time),
            )

        val hasChanges: Boolean get() = edited != stored.unchanged()

        val isShowingChanges: Boolean get() = hasChanges || writing.isRunning(EditorWrite.Save)

        val canSave: Boolean get() = hasChanges && account != null && !writing.isRunning

        val isAskingToLeave: Boolean get() = sheet == EditTransactionSheet.LeaveUnsaved

        val splitOffer: SplitOffer
            get() = when {
                type != TransactionType.Spend -> SplitOffer.None
                isShowingChanges -> SplitOffer.AfterSaving
                else -> SplitOffer.Ready
            }

        val canSplit: Boolean get() = splitOffer == SplitOffer.Ready && !writing.isRunning

        val typesOfferedFirst: List<TransactionType> get() = listOf(type) + (TransactionType.entries - type)

        fun categoriesOf(type: TransactionType): List<SelectableCategory> =
            categories.filter { it.categoryType == type.categoryType }

        fun categoriesMatching(query: String, type: TransactionType): List<SelectableCategory> =
            categoriesOf(type).matching(query)

        fun newCategoryFor(query: String): NewCategoryRequest = requestNewCategory(
            query = query,
            type = type.categoryType,
            categoriesOfItsType = categoriesOf(type),
            amountToSave = null,
        )
    }
}

private val SelectableCategory.transactionType: TransactionType
    get() = when (categoryType) {
        CategoryType.Spend -> TransactionType.Spend
        CategoryType.Income -> TransactionType.Income
    }

private fun Transaction.unchanged(): TransactionUpdate = TransactionUpdate(
    type = type,
    amount = amount,
    description = description,
    accountId = accountId,
    categoryId = categoryId,
    occurredAt = occurredAt,
)
