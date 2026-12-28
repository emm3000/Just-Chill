package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.presentation.mvi.UiState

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

enum class ProfileDialog { None, DeleteAccount, Import, Export }

private const val UNREAD_CATEGORIES: String =
    "No pudimos leer tus categorías: cambia de pestaña y vuelve para intentarlo de nuevo."

data class ProfileUiState(
    val op: ProfileOp = ProfileOp.None,
    val dialog: ProfileDialog = ProfileDialog.None,
    val csvFailure: CsvExportFailureUi? = null,
    val categoryCounts: CategoryCountsUi? = null,
    val hasCategoryReadFailed: Boolean = false,
    val lastExport: LastExportUi = LastExportUi.Never,
    val session: SessionUiState = SessionUiState.Initializing,
    val backupRow: BackupRowUi = BackupRowUi.NeedsAccount,
    val isCloudBackupAvailable: Boolean = false,
) : UiState {

    val categoriesLabel: String
        get() = when {
            categoryCounts != null -> "${categoryCounts.total} en total · ${categoryCounts.income} de ingreso"
            hasCategoryReadFailed -> UNREAD_CATEGORIES
            else -> ""
        }

    val hasCsvFailureWithNoSheet: Boolean
        get() = csvFailure != null && dialog != ProfileDialog.Export

    val isSignedIn: Boolean
        get() = session is SessionUiState.SignedIn

    val cloudBackupActionsEnabled: Boolean
        get() = isSignedIn && op == ProfileOp.None

    val canBackUpNow: Boolean
        get() = cloudBackupActionsEnabled && !showsBackupDestinationDisclosure

    val isBackingUp: Boolean
        get() = op == ProfileOp.BackingUp

    val backUpNowMeta: String
        get() = if (isBackingUp) "Respaldando…" else "Sube una copia a la nube"

    val isVerifyingBackup: Boolean
        get() = op == ProfileOp.VerifyingBackup

    val verifyBackupMeta: String
        get() = if (isVerifyingBackup) "Verificando…" else "Revisa que el último se pueda restaurar"

    val showsSignInRow: Boolean
        get() = isCloudBackupAvailable && session == SessionUiState.SignedOut

    val backupSentence: String
        get() = when {
            !isCloudBackupAvailable -> LOCAL_ONLY_SENTENCE
            isBackupRowLoading -> BACKUP_LOADING_SENTENCE
            else -> backupRow.toSentence()
        }

    val backupSeverity: BackupRowSeverity
        get() = if (isCloudBackupAvailable) backupRow.severity() else BackupRowSeverity.Normal

    private val isBackupRowLoading: Boolean
        get() = when (session) {
            SessionUiState.Initializing -> true
            SessionUiState.SignedOut -> false
            is SessionUiState.SignedIn -> backupRow == BackupRowUi.NeedsAccount
        }

    val showsBackupDestinationDisclosure: Boolean
        get() = backupRow == BackupRowUi.DisclosurePending

    val privacyMeta: String
        get() = when {
            session == SessionUiState.SignedOut -> "100 % local, sin cuenta"
            !isSignedIn -> "100 % local"
            isCloudBackupAvailable -> "En tu celular, con respaldo en tu cuenta"
            else -> "100 % local"
        }

    val accountLabel: String
        get() = (session as? SessionUiState.SignedIn)?.email ?: "Tu cuenta"

    val signOutMeta: String
        get() = if (op == ProfileOp.SigningOut) "Cerrando sesión…" else "Tus datos siguen en este teléfono"

    val deleteAccountMeta: String
        get() = if (op == ProfileOp.DeletingAccount) "Eliminando…" else "Borra tu cuenta y tus datos en la nube"

    val importWarning: String
        get() = if (session is SessionUiState.SignedIn) {
            "Tus movimientos, categorías y cuentas quedan tal cual el archivo. " +
                "Lo que no esté ahí se borra, y como tienes sesión iniciada también se " +
                "borra en tus otros dispositivos. No se puede deshacer."
        } else {
            "Tus movimientos, categorías y cuentas quedan tal cual el archivo. " +
                "Lo que no esté ahí se borra. No se puede deshacer."
        }

    val lastExportLabel: String
        get() = when (val export: LastExportUi = lastExport) {
            LastExportUi.Never -> "Nunca"
            is LastExportUi.DaysAgo -> "Último: ${daysAgoLabel(export.days)}"
        }
}

internal fun ProfileUiState.withDialog(dialog: ProfileDialog): ProfileUiState =
    copy(dialog = dialog, csvFailure = csvFailure?.takeUnless { failure -> failure.isShown })
