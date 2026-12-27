package com.emm.justchill.feature.profile

internal class ProfileEffectOutbox(private val send: (ProfileEffect) -> Unit) {

    private class HeldEffect(val effect: ProfileEffect, val isStillTrue: () -> Boolean)

    private var isShown: Boolean = true
    private var held: List<HeldEffect> = emptyList()

    fun post(effect: ProfileEffect, isStillTrue: () -> Boolean = { true }) {
        if (isShown) {
            send(effect)
            return
        }
        val worthReadingLater: ProfileEffect = effect.whileHidden() ?: return
        held += HeldEffect(worthReadingLater, isStillTrue)
    }

    fun onVisibilityChanged(isShown: Boolean) {
        this.isShown = isShown
        if (!isShown) return
        val readable: List<HeldEffect> = held.filter { it.isStillTrue() }
        held = emptyList()
        readable.forEach { send(it.effect) }
    }
}

private fun ProfileEffect.whileHidden(): ProfileEffect? = when (this) {
    is ProfileEffect.ShowError -> this
    is ProfileEffect.ExportReady -> ProfileEffect.Notify(ProfileMessage.ExportFailed)
    is ProfileEffect.CsvReady -> ProfileEffect.Notify(ProfileMessage.CsvExportFailed)
    is ProfileEffect.Notify -> takeIf { message.isWorthReadingLater() }
}

internal fun ProfileMessage.isStillTrue(lastBackupAtNotice: Long?, lastBackupAt: Long?): Boolean {
    val isOutdated: Boolean = this is ProfileMessage.BackupNotVerified && lastBackupAt != lastBackupAtNotice
    return isWorthReadingLater() && !isOutdated
}

private fun ProfileMessage.isWorthReadingLater(): Boolean = when (this) {
    ProfileMessage.SessionClosed,
    ProfileMessage.AccountDeleted,
    ProfileMessage.ExportDone,
    is ProfileMessage.ImportDone,
    ProfileMessage.OperationInProgress,
    ProfileMessage.BackupDone,
    is ProfileMessage.BackupVerified,
    is ProfileMessage.BackupFailed,
    ProfileMessage.BackupNeedsAccount,
    ProfileMessage.BackupNeedsDisclosure,
    -> false

    ProfileMessage.SessionClosedLocallyOnly,
    ProfileMessage.ExportFailed,
    ProfileMessage.CsvExportFailed,
    ProfileMessage.ImportFailed,
    is ProfileMessage.BackupNotVerified,
    ProfileMessage.BackupVerifyFailed,
    -> true
}
