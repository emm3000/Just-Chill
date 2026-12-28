package com.emm.justchill.feature.profile

internal class ProfileEffectOutbox(private val send: (ProfileEffect) -> Unit) {

    var isShown: Boolean = true
        private set
    private var held: List<ProfileEffect> = emptyList()

    fun post(effect: ProfileEffect) {
        if (isShown) {
            send(effect)
            return
        }
        val worthReadingLater: ProfileEffect = effect.whileHidden() ?: return
        held += worthReadingLater
    }

    fun onVisibilityChanged(isShown: Boolean) {
        this.isShown = isShown
        if (!isShown) return
        val readable: List<ProfileEffect> = held.filter { effect ->
            effect !is ProfileEffect.Notify || effect.isStillTrue()
        }
        held = emptyList()
        readable.forEach(send)
    }
}

private fun ProfileEffect.whileHidden(): ProfileEffect? = when (this) {
    is ProfileEffect.ShowError -> this
    is ProfileEffect.ShowReadError -> null
    ProfileEffect.PickCopy -> null
    is ProfileEffect.ExportReady -> ProfileEffect.Notify(ProfileMessage.ExportFailed)
    is ProfileEffect.CsvReady -> ProfileEffect.Notify(ProfileMessage.CsvExportFailed)
    is ProfileEffect.Notify -> takeIf { message.isWorthReadingLater() }
}

internal fun ProfileEffect.Notify.isWorthReadingLater(): Boolean = message.isWorthReadingLater() && isStillTrue()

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
    ProfileMessage.ExportIncomplete,
    ProfileMessage.CsvExportFailed,
    ProfileMessage.ImportFailed,
    is ProfileMessage.BackupNotVerified,
    ProfileMessage.BackupVerifyFailed,
    -> true
}
