package com.emm.justchill.feature.profile.choose

import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshot
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.presentation.mvi.UiState
import com.emm.justchill.feature.profile.cloud.CopyMoment
import com.emm.justchill.feature.profile.identity.SessionUiState
import com.emm.justchill.feature.profile.replace.ReplaceFailure
import com.emm.justchill.feature.profile.replace.ReplaceQuestion
import com.emm.justchill.feature.profile.replace.ReplaceStep
import kotlinx.datetime.LocalDate

data class ChooseCopyUiState(
    val isAfterSignIn: Boolean,
    val today: LocalDate,
    val session: SessionUiState = SessionUiState.Initializing,
    val copies: AccountCopies = AccountCopies.Loading,
    val copyOnItsWay: CloudSnapshot? = null,
    val sheet: ChooseCopySheet = ChooseCopySheet.None,
) : UiState {

    val canChoose: Boolean
        get() = copyOnItsWay == null && sheet == ChooseCopySheet.None

    val canKeepThePhone: Boolean
        get() = isAfterSignIn && copies is AccountCopies.Listed
}

internal fun ChooseCopyUiState.questionAt(step: ReplaceStep): ReplaceQuestion? =
    (sheet as? ChooseCopySheet.Replace)?.question?.takeIf { question: ReplaceQuestion -> question.step == step }

internal fun ChooseCopyUiState.askingAgainWithPhoneNotCompared(failure: ReplaceFailure): ChooseCopyUiState =
    when (sheet) {
        is ChooseCopySheet.Replace ->
            copy(sheet = ChooseCopySheet.Replace(sheet.question.askingAgainWithPhoneNotCompared(failure)))

        ChooseCopySheet.None,
        ChooseCopySheet.CloudConsent,
        is ChooseCopySheet.Refused,
        -> this
    }

internal fun ChooseCopyUiState.failingToBring(copy: CloudSnapshot, error: DomainException): ChooseCopyUiState =
    when (error) {
        is DomainException.Unauthorized -> copy(copies = AccountCopies.NeedsSession, copyOnItsWay = null)

        is DomainException.NotFound,
        is DomainException.UndoRefused,
        is DomainException.ValidationError,
        is DomainException.DatabaseError,
        is DomainException.DatabaseReadError,
        is DomainException.Busy,
        is DomainException.NetworkUnavailable,
        is DomainException.RemoteRejected,
        is DomainException.BackupsNotErased,
        is DomainException.IdentityNotDeleted,
        is DomainException.Unknown,
        is DomainException.SerializationError,
        -> refusing(copy, error.toCopyRefusal())
    }

private fun ChooseCopyUiState.refusing(copy: CloudSnapshot, reason: CopyRefusal): ChooseCopyUiState {
    val listed: List<CloudSnapshot> = (copies as? AccountCopies.Listed)?.newestFirst.orEmpty()
    val before: CloudSnapshot? = listed.dropWhile { it != copy }.drop(1).firstOrNull()
    val refused = RefusedCopy(
        copy = copy,
        reason = reason,
        before = before?.let { CopyMoment(takenAt = it.takenAtLocalTime, today = today) },
        hasOthers = listed.any { it != copy },
    )
    return copy(copyOnItsWay = null, sheet = ChooseCopySheet.Refused(refused))
}
