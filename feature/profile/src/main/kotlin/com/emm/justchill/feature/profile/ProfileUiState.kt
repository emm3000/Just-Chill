package com.emm.justchill.feature.profile

import com.emm.justchill.core.presentation.format.wholeSolesFormatted
import com.emm.justchill.core.presentation.mvi.UiState
import com.emm.justchill.core.presentation.theme.ThemeChoice
import com.emm.justchill.feature.profile.cloud.CloudCopyStatus
import com.emm.justchill.feature.profile.cloud.daysAgoLabel
import com.emm.justchill.feature.profile.identity.SessionUiState
import com.emm.justchill.feature.profile.phrase.accountNamesLine
import com.emm.justchill.feature.profile.replace.ReplaceFailure
import com.emm.justchill.feature.profile.replace.ReplaceQuestion
import com.emm.justchill.feature.profile.replace.ReplaceStep

sealed interface LastExportUi {

    data object Never : LastExportUi

    data class DaysAgo(val days: Int) : LastExportUi
}

enum class ProfileOp { None, Exporting, Importing, BackingUp }

data class ProfileUiState(
    val op: ProfileOp = ProfileOp.None,
    val dialog: ProfileDialog = ProfileDialog.None,
    val csvFailure: CsvExportFailureUi? = null,
    val monthlyLimit: MonthlyLimitUi = MonthlyLimitUi.Reading,
    val categoryCount: Int? = null,
    val hasCategoryReadFailed: Boolean = false,
    val accountNames: List<String>? = null,
    val hasAccountReadFailed: Boolean = false,
    val lastExport: LastExportUi = LastExportUi.Never,
    val session: SessionUiState = SessionUiState.Initializing,
    val cloudCopy: CloudCopyStatus = CloudCopyStatus.Loading,
    val isCloudBackupAvailable: Boolean = false,
    val isLookingForCopies: Boolean = false,
    val theme: ThemeChoice = ThemeChoice.Dark,
    val isChoosingFile: Boolean = false,
    val hasCopyToTell: Boolean = false,
) : UiState {

    val limitLine: String?
        get() = when (monthlyLimit) {
            MonthlyLimitUi.Reading -> null
            MonthlyLimitUi.Unreadable -> "No pudimos leer tu límite"
            is MonthlyLimitUi.Answered -> monthlyLimit.amount?.wholeSolesFormatted() ?: "Sin límite"
        }

    val categoriesLine: String?
        get() = when {
            categoryCount != null -> categoryCountLine(categoryCount)
            hasCategoryReadFailed -> "No pudimos leer tus categorías"
            else -> null
        }

    val accountsLine: String?
        get() = when {
            accountNames != null -> accountNamesLine(accountNames)
            hasAccountReadFailed -> "No pudimos leer con qué pagas"
            else -> null
        }

    val hasCsvFailureWithNoSheet: Boolean
        get() = csvFailure != null && dialog != ProfileDialog.Export

    val shouldAskToSignIn: Boolean
        get() = isCloudBackupAvailable && session == SessionUiState.SignedOut

    val hasIdentitySection: Boolean
        get() = session is SessionUiState.SignedIn

    val exportLine: String
        get() = when {
            op == ProfileOp.Exporting -> "Preparando…"
            lastExport is LastExportUi.DaysAgo -> "La última vez, ${daysAgoLabel(lastExport.days)}"
            else -> "No tenemos registro de uno"
        }

    val importLine: String
        get() = when {
            op == ProfileOp.Importing -> "Trayendo tu copia…"
            isCloudBackupAvailable -> "Desde tu cuenta o un archivo"
            else -> "Desde un archivo que guardaste"
        }
}

private fun categoryCountLine(count: Int): String = when (count) {
    0 -> "Todavía no tienes ninguna"
    1 -> "1 categoría"
    else -> "$count categorías"
}

internal fun ProfileUiState.withCloudCopy(status: CloudCopyStatus): ProfileUiState {
    val isConsentSettled: Boolean = dialog == ProfileDialog.CloudConsent && status != CloudCopyStatus.ConsentPending
    return copy(cloudCopy = status, dialog = if (isConsentSettled) ProfileDialog.None else dialog)
}

internal fun ProfileUiState.askingConsentOverThePage(): ProfileUiState {
    val canAsk: Boolean = dialog == ProfileDialog.None && cloudCopy == CloudCopyStatus.ConsentPending
    return if (canAsk) withDialog(ProfileDialog.CloudConsent) else this
}

internal fun ProfileUiState.withoutConsent(): ProfileUiState =
    if (dialog == ProfileDialog.CloudConsent) withDialog(ProfileDialog.None) else this

internal fun ProfileUiState.questionAt(step: ReplaceStep): ReplaceQuestion? =
    (dialog as? ProfileDialog.Replace)?.question?.takeIf { question -> question.step == step }

internal fun ProfileUiState.askingAgain(failure: ReplaceFailure?): ProfileUiState = when (dialog) {
    is ProfileDialog.Replace -> copy(dialog = ProfileDialog.Replace(dialog.question.askingAgain(failure)))
    else -> this
}

internal fun ProfileUiState.askingAgainWithPhoneNotCompared(failure: ReplaceFailure): ProfileUiState = when (dialog) {
    is ProfileDialog.Replace ->
        copy(dialog = ProfileDialog.Replace(dialog.question.askingAgainWithPhoneNotCompared(failure)))

    else -> this
}

internal fun ProfileUiState.withDialog(dialog: ProfileDialog): ProfileUiState =
    copy(dialog = dialog, csvFailure = csvFailure?.takeUnless { failure -> failure.isShown })
