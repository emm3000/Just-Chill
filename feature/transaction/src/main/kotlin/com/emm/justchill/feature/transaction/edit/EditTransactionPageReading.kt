package com.emm.justchill.feature.transaction.edit

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.presentation.editor.EditorWrite

internal fun EditTransactionPage.afterReading(read: ReadMovement): EditTransactionPage {
    val editing: EditTransactionPage.Editing? = this as? EditTransactionPage.Editing
    val isDeleting: Boolean = editing?.writing?.isRunning(EditorWrite.Delete) == true
    return when {
        read.stored == null -> if (isDeleting) this else EditTransactionPage.Gone

        editing == null -> EditTransactionPage.Editing(read.stored, read.accounts, read.categories)

        else -> editing.copy(
            stored = read.stored,
            accounts = read.accounts,
            categories = read.categories,
            edits = editing.editsStillPossible(read),
            noteRewriteCount = editing.rewritesOfNoteAfter(read.stored),
            isStale = false,
        )
    }
}

private fun EditTransactionPage.Editing.rewritesOfNoteAfter(read: Transaction): Int {
    val isRewritten: Boolean = typedNote == null && edits.note == null && read.description != stored.description
    return if (isRewritten) noteRewriteCount + 1 else noteRewriteCount
}

internal fun EditTransactionPage.afterFailedRead(): EditTransactionPage =
    this as? EditTransactionPage.Editing ?: EditTransactionPage.Unreadable(isRetrying = false)

private fun EditTransactionPage.Editing.editsStillPossible(read: ReadMovement): MovementEdits = edits.copy(
    accountId = edits.accountId?.takeIf { id -> read.accounts.any { account: Account -> account.accountId == id } },
    category = edits.category?.takeUnless { edit: CategoryEdit ->
        edit is CategoryEdit.Picked && categories.holds(edit.category) && !read.categories.holds(edit.category)
    },
)

private fun List<SelectableCategory>.holds(category: SelectableCategory): Boolean =
    any { it.categoryId == category.categoryId }
