package com.emm.justchill.feature.profile

internal fun ProfileEffect.whileHidden(): ProfileEffect? = when (this) {
    is ProfileEffect.ShowError -> this
    is ProfileEffect.ExportReady -> ProfileEffect.Notify(ProfileMessage.ExportFailed)
    is ProfileEffect.CsvReady -> ProfileEffect.Notify(ProfileMessage.CsvExportFailed)
    is ProfileEffect.Notify -> takeIf { message.staysTrueUntilRead() }
}

private fun ProfileMessage.staysTrueUntilRead(): Boolean = when (this) {
    ProfileMessage.SessionClosed,
    ProfileMessage.AccountDeleted,
    ProfileMessage.ExportDone,
    is ProfileMessage.ImportDone,
    ProfileMessage.OperationInProgress,
    ProfileMessage.BackupDone,
    is ProfileMessage.BackupVerified,
    -> false

    ProfileMessage.SessionClosedLocallyOnly,
    ProfileMessage.ExportFailed,
    ProfileMessage.CsvExportFailed,
    ProfileMessage.ImportFailed,
    is ProfileMessage.BackupFailed,
    ProfileMessage.BackupNeedsAccount,
    ProfileMessage.BackupNeedsDisclosure,
    is ProfileMessage.BackupNotVerified,
    ProfileMessage.BackupVerifyFailed,
    -> true
}
