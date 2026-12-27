package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.backup.BackupRowCounts
import com.emm.justchill.core.domain.shared.backup.BackupVerification
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProfileEffectOutboxTest {

    private val sent: MutableList<ProfileEffect> = mutableListOf()
    private val outbox = ProfileEffectOutbox(send = { effect -> sent += effect })

    @Test
    fun `an effect posted while the screen is shown goes out as it is`() {
        val export = ProfileEffect.ExportReady("backup.json", "{}")

        outbox.post(export)

        assertEquals(listOf<ProfileEffect>(export), sent)
    }

    @Test
    fun `a file that was ready while hidden is read later as not exported`() {
        val readLater: List<ProfileEffect> = readAfterHiding(
            ProfileEffect.ExportReady("backup.json", "{}"),
            ProfileEffect.CsvReady("movements.csv", ""),
        )

        assertEquals(
            listOf<ProfileEffect>(
                ProfileEffect.Notify(ProfileMessage.ExportFailed),
                ProfileEffect.Notify(ProfileMessage.CsvExportFailed),
            ),
            readLater,
        )
    }

    @Test
    fun `a failure that only this screen can undo is read later`() {
        val failures: List<ProfileEffect> = listOf(
            ProfileEffect.Notify(ProfileMessage.ExportFailed),
            ProfileEffect.Notify(ProfileMessage.CsvExportFailed),
            ProfileEffect.Notify(ProfileMessage.SessionClosedLocallyOnly),
            ProfileEffect.Notify(ProfileMessage.BackupNotVerified(pairsInspected = 2)),
        )

        assertEquals(failures, readAfterHiding(*failures.toTypedArray()))
    }

    @Test
    fun `a success that finished while hidden is never read`() {
        val rowCounts = BackupRowCounts(
            accounts = 1,
            categories = 1,
            transactions = 1,
            recurringMovements = 0,
            loans = 0,
            loanPayments = 0,
        )
        val successes: List<ProfileEffect> = listOf(
            ProfileMessage.SessionClosed,
            ProfileMessage.AccountDeleted,
            ProfileMessage.ExportDone,
            ProfileMessage.ImportDone(transactions = 1, recurring = 0, loans = 0, loanPayments = 0),
            ProfileMessage.BackupDone,
            ProfileMessage.BackupVerified(BackupVerification.Verified("backup.json", rowCounts, isNewestPair = true)),
        ).map(ProfileEffect::Notify)

        assertEquals(emptyList(), readAfterHiding(*successes.toTypedArray()))
    }

    @Test
    fun `a held effect is read once`() {
        readAfterHiding(ProfileEffect.Notify(ProfileMessage.ExportFailed))

        assertEquals(emptyList(), readAfterHiding())
    }

    @Test
    fun `an unrestorable backup stops being true once a newer one exists`() {
        val message = ProfileMessage.BackupNotVerified(pairsInspected = 2)

        assertTrue(message.isStillTrue(lastBackupAtNotice = 1_000L, lastBackupAt = 1_000L))
        assertFalse(message.isStillTrue(lastBackupAtNotice = 1_000L, lastBackupAt = 2_000L))
    }

    @Test
    fun `a failed export is still true after a newer backup, and a finished one is not worth repeating`() {
        assertTrue(ProfileMessage.ExportFailed.isStillTrue(lastBackupAtNotice = 1_000L, lastBackupAt = 2_000L))
        assertFalse(ProfileMessage.ExportDone.isStillTrue(lastBackupAtNotice = 1_000L, lastBackupAt = 1_000L))
    }

    private fun readAfterHiding(vararg effects: ProfileEffect): List<ProfileEffect> {
        outbox.onVisibilityChanged(isShown = false)
        effects.forEach { effect -> outbox.post(effect) }
        sent.clear()
        outbox.onVisibilityChanged(isShown = true)
        return sent.toList()
    }
}
