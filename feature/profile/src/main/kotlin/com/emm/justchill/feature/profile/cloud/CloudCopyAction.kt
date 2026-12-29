package com.emm.justchill.feature.profile.cloud

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason

enum class CloudCopyAction(val label: String) {
    SignIn("Entrar"),
    ReviewConsent("Revisar"),
    DecideOnCopies("Elegir"),
    MakeTheFirst("Hacerla ahora"),
    MakeAnother("Hacer una copia ahora"),
    CatchUp("Hacer una copia"),
    UploadAgain("Reintentar"),
    ReadAgain("Reintentar"),
    OpenIdentity("Ver tu cuenta"),
}

internal fun CloudCopyStatus.action(): CloudCopyAction? = when (this) {
    CloudCopyStatus.Loading,
    CloudCopyStatus.Uploading,
    CloudCopyStatus.NothingToCopy,
    -> null

    CloudCopyStatus.NeedsAccount -> CloudCopyAction.SignIn

    CloudCopyStatus.ConsentPending -> CloudCopyAction.ReviewConsent

    CloudCopyStatus.AwaitingDecision,
    is CloudCopyStatus.TakenByAnotherPhone,
    is CloudCopyStatus.SharedWithAnotherPhone,
    -> CloudCopyAction.DecideOnCopies

    CloudCopyStatus.NotMadeYet -> CloudCopyAction.MakeTheFirst

    CloudCopyStatus.Unreadable -> CloudCopyAction.ReadAgain

    is CloudCopyStatus.Failed ->
        if (reason == BackupFailureReason.Unauthorized) CloudCopyAction.OpenIdentity else CloudCopyAction.UploadAgain

    is CloudCopyStatus.Stale -> CloudCopyAction.CatchUp

    is CloudCopyStatus.NotConfirmed -> CloudCopyAction.MakeAnother.takeIf { hasSomethingToCopy }

    is CloudCopyStatus.UpToDate -> CloudCopyAction.MakeAnother.takeIf { hasSomethingToCopy }

    is CloudCopyStatus.BroughtBack -> CloudCopyAction.MakeAnother.takeIf { hasSomethingToCopy }
}

internal fun cloudCopyActionHandler(
    onSignIn: () -> Unit,
    onReviewConsent: () -> Unit,
    onDecideOnCopies: () -> Unit,
    onCopy: () -> Unit,
    onReadAgain: () -> Unit,
    onOpenIdentity: () -> Unit,
): (CloudCopyAction) -> Unit = { action: CloudCopyAction ->
    when (action) {
        CloudCopyAction.SignIn -> onSignIn()

        CloudCopyAction.ReviewConsent -> onReviewConsent()

        CloudCopyAction.DecideOnCopies -> onDecideOnCopies()

        CloudCopyAction.MakeTheFirst,
        CloudCopyAction.MakeAnother,
        CloudCopyAction.CatchUp,
        CloudCopyAction.UploadAgain,
        -> onCopy()

        CloudCopyAction.ReadAgain -> onReadAgain()

        CloudCopyAction.OpenIdentity -> onOpenIdentity()
    }
}
