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
        val readable: List<ProfileEffect> = held
        held = emptyList()
        readable.forEach(send)
    }
}

private fun ProfileEffect.whileHidden(): ProfileEffect? = when (this) {
    is ProfileEffect.ShowError -> this
    is ProfileEffect.ShowReadError -> null
    ProfileEffect.PickCopy -> null
    ProfileEffect.OfferCopies -> null
    is ProfileEffect.ExportReady -> ProfileEffect.Notify(ProfileMessage.ExportFailed)
    is ProfileEffect.CsvReady -> ProfileEffect.Notify(ProfileMessage.CsvExportFailed)
    is ProfileEffect.Notify -> takeIf { message.isWorthReadingLater() }
}

internal fun ProfileEffect.Notify.isWorthReadingLater(): Boolean = message.isWorthReadingLater()

private fun ProfileMessage.isWorthReadingLater(): Boolean = when (this) {
    ProfileMessage.ExportDone,
    is ProfileMessage.ImportDone,
    ProfileMessage.OperationInProgress,
    ProfileMessage.BackupDone,
    is ProfileMessage.BackupFailed,
    -> false

    ProfileMessage.ExportFailed,
    ProfileMessage.ExportIncomplete,
    ProfileMessage.CsvExportFailed,
    ProfileMessage.ImportFailed,
    -> true
}
