package com.emm.justchill.feature.transaction.capture

import androidx.lifecycle.SavedStateHandle
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.amount.TypedAmount
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val DRAFT: String = "draft"

private val draftJson: Json = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
}

@Serializable
internal data class SavedPadDraft(
    val amount: String = "",
    val note: String = "",
    val typedNote: String? = null,
    val type: TransactionType = TransactionType.Spend,
    val date: LocalDate? = null,
    val accountId: String? = null,
    val isPreselectConsumed: Boolean = false,
    val movementId: String? = null,
    val sheet: AddTransactionSheet? = null,
    val takenBackTime: LocalTime? = null,
    val isAlreadyNoted: Boolean = false,
    val savedDayOne: LocalDate? = null,
    val savedCents: Long? = null,
    val savedCategory: String? = null,
)

internal fun SavedStateHandle.keepDraftOf(state: AddTransactionUiState) {
    set(DRAFT, draftJson.encodeToString(state.toDraft()))
}

internal fun AddTransactionUiState.withDraftIn(savedState: SavedStateHandle): AddTransactionUiState {
    val json: String = savedState.get<String>(DRAFT) ?: return this
    return try {
        showing(draftJson.decodeFromString<SavedPadDraft>(json))
    } catch (_: IllegalArgumentException) {
        this
    }
}

private fun AddTransactionUiState.toDraft(): SavedPadDraft {
    val saved: SavedMovement? = (attempt as? SaveAttempt.Done)?.movement
    return SavedPadDraft(
        amount = typed.text,
        note = note,
        typedNote = typedNote,
        type = transactionType,
        date = date,
        accountId = accountId?.value,
        isPreselectConsumed = isPreselectConsumed,
        movementId = movementId?.value,
        sheet = openSheet,
        takenBackTime = takenBackTime,
        isAlreadyNoted = attempt is SaveAttempt.AlreadyNoted,
        savedDayOne = saved?.month?.dates()?.first(),
        savedCents = saved?.amount?.cents,
        savedCategory = saved?.categoryName,
    )
}

private fun AddTransactionUiState.showing(draft: SavedPadDraft): AddTransactionUiState = copy(
    typed = TypedAmount(draft.amount),
    note = draft.note,
    typedNote = draft.typedNote,
    transactionType = draft.type,
    date = draft.date,
    accountId = draft.accountId?.let(::AccountId),
    isPreselectConsumed = draft.isPreselectConsumed,
    movementId = draft.movementId?.let(::TransactionId),
    openSheet = draft.sheet,
    takenBackTime = draft.takenBackTime,
    attempt = draft.attempt(),
)

private fun SavedPadDraft.attempt(): SaveAttempt {
    if (savedDayOne != null && savedCents != null) {
        return SaveAttempt.Done(
            SavedMovement(YearMonth.of(savedDayOne), Money(savedCents), savedCategory, undoable = null),
        )
    }
    return if (isAlreadyNoted) SaveAttempt.AlreadyNoted(canNoteAnother = false) else SaveAttempt.None
}
