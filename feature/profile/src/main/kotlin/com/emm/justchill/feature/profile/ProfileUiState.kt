package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.presentation.mvi.UiState
import com.emm.justchill.core.presentation.theme.ThemeChoice

sealed interface SessionUiState {
    data object Initializing : SessionUiState
    data object SignedOut : SessionUiState
    data class SignedIn(val email: String?) : SessionUiState
}

sealed interface LastExportUi {

    data object Never : LastExportUi

    data class DaysAgo(val days: Int) : LastExportUi
}

sealed interface LastSnapshot {

    data object None : LastSnapshot

    data object AgeUnknown : LastSnapshot

    data class DaysAgo(val days: Int, val isStale: Boolean) : LastSnapshot
}

enum class BackupRowSeverity { Normal, Warning, Danger }

sealed interface BackupRowUi {

    data object BackingUp : BackupRowUi

    data object NeedsAccount : BackupRowUi

    data object DisclosurePending : BackupRowUi

    data object Never : BackupRowUi

    data object Unreadable : BackupRowUi

    data class Failed(val reason: BackupFailureReason?, val lastSnapshot: LastSnapshot) : BackupRowUi

    data class Stale(val daysSinceLastBackup: Int) : BackupRowUi

    data class UpToDate(val daysSinceLastBackup: Int) : BackupRowUi
}

fun BackupRowUi.severity(): BackupRowSeverity = when (this) {
    BackupRowUi.NeedsAccount,
    BackupRowUi.BackingUp,
    BackupRowUi.Never,
    -> BackupRowSeverity.Normal

    BackupRowUi.DisclosurePending -> BackupRowSeverity.Warning

    BackupRowUi.Unreadable -> BackupRowSeverity.Warning

    is BackupRowUi.UpToDate -> BackupRowSeverity.Normal

    is BackupRowUi.Stale -> BackupRowSeverity.Warning

    is BackupRowUi.Failed -> when (val snapshot = lastSnapshot) {
        LastSnapshot.None -> BackupRowSeverity.Danger
        LastSnapshot.AgeUnknown -> BackupRowSeverity.Warning
        is LastSnapshot.DaysAgo -> if (snapshot.isStale) BackupRowSeverity.Danger else BackupRowSeverity.Warning
    }
}

enum class ProfileOp { None, Exporting, Importing, DeletingAccount, SigningOut, BackingUp, VerifyingBackup }

data class ProfileUiState(
    val op: ProfileOp = ProfileOp.None,
    val dialog: ProfileDialog = ProfileDialog.None,
    val csvFailure: CsvExportFailureUi? = null,
    val categoryCount: Int? = null,
    val hasCategoryReadFailed: Boolean = false,
    val accountNames: List<String>? = null,
    val hasAccountReadFailed: Boolean = false,
    val lastExport: LastExportUi = LastExportUi.Never,
    val session: SessionUiState = SessionUiState.Initializing,
    val backupRow: BackupRowUi = BackupRowUi.NeedsAccount,
    val isCloudBackupAvailable: Boolean = false,
    val theme: ThemeChoice = ThemeChoice.Dark,
    val isChoosingFile: Boolean = false,
) : UiState {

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

    val isSignedIn: Boolean
        get() = session is SessionUiState.SignedIn

    val cloudBackupActionsEnabled: Boolean
        get() = isSignedIn && op == ProfileOp.None

    val canBackUpNow: Boolean
        get() = cloudBackupActionsEnabled && !showsBackupDestinationDisclosure

    val shouldAskToSignIn: Boolean
        get() = isCloudBackupAvailable && session == SessionUiState.SignedOut

    val hasIdentitySection: Boolean
        get() = isCloudBackupAvailable && isSignedIn

    val backupText: BackupText
        get() = if (isBackupRowLoading) loadingBackupText else backupRow.toText()

    val backupLine: String
        get() = when {
            op == ProfileOp.VerifyingBackup -> "Verificando…"
            isBackupRowLoading -> loadingBackupText.title
            else -> backupRow.toLine()
        }

    val backupSeverity: BackupRowSeverity
        get() = if (isCloudBackupAvailable) backupRow.severity() else BackupRowSeverity.Normal

    val backupSheetParagraphs: List<String>
        get() = listOfNotNull(
            backupText.detail,
            BACKUP_DESTINATION_DISCLOSURE.takeIf { showsBackupDestinationDisclosure },
        )

    private val isBackupRowLoading: Boolean
        get() = when (session) {
            SessionUiState.Initializing -> true
            SessionUiState.SignedOut -> false
            is SessionUiState.SignedIn -> backupRow == BackupRowUi.NeedsAccount
        }

    val showsBackupDestinationDisclosure: Boolean
        get() = backupRow == BackupRowUi.DisclosurePending

    val identityLabel: String
        get() = (session as? SessionUiState.SignedIn)?.email ?: "Tu cuenta"

    val identityLine: String
        get() = when (op) {
            ProfileOp.SigningOut -> "Cerrando sesión…"

            ProfileOp.DeletingAccount -> "Eliminando…"

            ProfileOp.None,
            ProfileOp.Exporting,
            ProfileOp.Importing,
            ProfileOp.BackingUp,
            ProfileOp.VerifyingBackup,
            -> "Solo sirve para tu copia"
        }

    val exportLine: String
        get() = when {
            op == ProfileOp.Exporting -> "Preparando…"
            lastExport is LastExportUi.DaysAgo -> "La última vez, ${daysAgoLabel(lastExport.days)}"
            else -> "No tenemos registro de uno"
        }

    val importLine: String
        get() = if (op == ProfileOp.Importing) "Trayendo tu copia…" else "Desde un archivo que guardaste"
}

private fun categoryCountLine(count: Int): String = when (count) {
    0 -> "Todavía no tienes ninguna"
    1 -> "1 categoría"
    else -> "$count categorías"
}

internal fun ProfileUiState.withSession(session: SessionUiState): ProfileUiState = copy(
    session = session,
    dialog = if (session == SessionUiState.SignedOut && dialog.needsSession()) ProfileDialog.None else dialog,
)

internal fun ProfileUiState.backUpRefusal(): ProfileMessage? = when {
    op != ProfileOp.None -> ProfileMessage.OperationInProgress
    session !is SessionUiState.SignedIn -> ProfileMessage.BackupNeedsAccount
    backupRow == BackupRowUi.DisclosurePending -> ProfileMessage.BackupNeedsDisclosure
    else -> null
}

internal fun ProfileUiState.verifyRefusal(): ProfileMessage? = when {
    op != ProfileOp.None -> ProfileMessage.OperationInProgress
    session !is SessionUiState.SignedIn -> ProfileMessage.BackupNeedsAccount
    else -> null
}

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
