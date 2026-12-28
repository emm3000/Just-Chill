package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.backup.BackupRowCounts
import com.emm.justchill.core.domain.shared.backup.BackupVerification
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.transaction.TransactionsCsvScope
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
            ProfileEffect.CsvReady(TransactionsCsvScope.Everything, "movements.csv", ""),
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
    fun `a read error posted while hidden is not read later`() {
        val readError = ProfileEffect.ShowReadError(DomainException.DatabaseReadError(IllegalStateException("disk")))

        assertEquals(emptyList(), readAfterHiding(readError))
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
        ).map { message -> ProfileEffect.Notify(message) }

        assertEquals(emptyList(), readAfterHiding(*successes.toTypedArray()))
    }

    @Test
    fun `a held effect is read once`() {
        readAfterHiding(ProfileEffect.Notify(ProfileMessage.ExportFailed))

        assertEquals(emptyList(), readAfterHiding())
    }

    @Test
    fun `a notice is worth reading later only when it reports a failure that is still true`() {
        assertTrue(ProfileEffect.Notify(ProfileMessage.ExportFailed).isWorthReadingLater())
        assertFalse(ProfileEffect.Notify(ProfileMessage.ExportFailed) { false }.isWorthReadingLater())
        assertFalse(ProfileEffect.Notify(ProfileMessage.ExportDone).isWorthReadingLater())
    }

    private fun readAfterHiding(vararg effects: ProfileEffect): List<ProfileEffect> {
        outbox.onVisibilityChanged(isShown = false)
        effects.forEach { effect -> outbox.post(effect) }
        sent.clear()
        outbox.onVisibilityChanged(isShown = true)
        return sent.toList()
    }
}
