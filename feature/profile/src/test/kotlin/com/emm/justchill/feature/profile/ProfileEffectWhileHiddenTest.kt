package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.backup.BackupVerification
import com.emm.justchill.core.domain.shared.error.DomainException
import io.mockk.mockk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ProfileEffectWhileHiddenTest {

    @Test
    fun `a file that is ready becomes the notice that it was not exported`() {
        assertEquals(
            ProfileEffect.Notify(ProfileMessage.ExportFailed),
            ProfileEffect.ExportReady("backup.json", "{}").whileHidden(),
        )
        assertEquals(
            ProfileEffect.Notify(ProfileMessage.CsvExportFailed),
            ProfileEffect.CsvReady("movements.csv", "").whileHidden(),
        )
    }

    @Test
    fun `whatever says the data or the session is not safe is kept`() {
        val kept: List<ProfileEffect> = listOf(
            ProfileMessage.ExportFailed,
            ProfileMessage.CsvExportFailed,
            ProfileMessage.ImportFailed,
            ProfileMessage.SessionClosedLocallyOnly,
            ProfileMessage.BackupFailed(BackupFailureReason.entries.first()),
            ProfileMessage.BackupNeedsAccount,
            ProfileMessage.BackupNeedsDisclosure,
            ProfileMessage.BackupNotVerified(pairsInspected = 0),
            ProfileMessage.BackupVerifyFailed,
        ).map(ProfileEffect::Notify) + ProfileEffect.ShowError(DomainException.Busy("database locked"))

        assertEquals(kept, kept.map { effect -> effect.whileHidden() })
    }

    @Test
    fun `a finished success is dropped`() {
        val dropped: List<ProfileMessage> = listOf(
            ProfileMessage.SessionClosed,
            ProfileMessage.AccountDeleted,
            ProfileMessage.ExportDone,
            ProfileMessage.ImportDone(transactions = 1, recurring = 0, loans = 0, loanPayments = 0),
            ProfileMessage.OperationInProgress,
            ProfileMessage.BackupDone,
            ProfileMessage.BackupVerified(mockk<BackupVerification.Verified>()),
        )

        dropped.forEach { message -> assertNull(ProfileEffect.Notify(message).whileHidden(), "$message") }
    }
}
