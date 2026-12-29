package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.feature.profile.replace.LandedCopy
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProfileEffectOutboxTest {

    private val sent: MutableList<ProfileEffect> = mutableListOf()
    private val aDay = LocalDate(2026, Month.DECEMBER, 28)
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
    fun `a read error posted while hidden is not read later`() {
        val readError = ProfileEffect.ShowReadError(
            DomainException.DatabaseReadError(IllegalStateException("disk"), isDefect = true),
        )

        assertEquals(emptyList(), readAfterHiding(readError))
    }

    @Test
    fun `a failure that only this screen can undo is read later`() {
        val failures: List<ProfileEffect> = listOf(
            ProfileEffect.Notify(ProfileMessage.ExportFailed),
            ProfileEffect.Notify(ProfileMessage.CsvExportFailed),
            ProfileEffect.Notify(ProfileMessage.ExportIncomplete),
        )

        assertEquals(failures, readAfterHiding(*failures.toTypedArray()))
    }

    @Test
    fun `a success that finished while hidden is never read`() {
        val successes: List<ProfileEffect> = listOf(
            ProfileMessage.ExportDone,
            ProfileMessage.BackupDone,
        ).map { message -> ProfileEffect.Notify(message) }

        assertEquals(emptyList(), readAfterHiding(*successes.toTypedArray()))
    }

    @Test
    fun `a copy that landed while hidden is told on the way back`() {
        val landed = ProfileEffect.Notify(
            ProfileMessage.ImportDone(LandedCopy(aDay, aDay, movements = 1, debts = 0)),
        )

        assertEquals(listOf<ProfileEffect>(landed), readAfterHiding(landed))
    }

    @Test
    fun `a held effect is read once`() {
        readAfterHiding(ProfileEffect.Notify(ProfileMessage.ExportFailed))

        assertEquals(emptyList(), readAfterHiding())
    }

    @Test
    fun `a notice of a file that was not exported is worth reading later`() {
        assertTrue(ProfileEffect.Notify(ProfileMessage.ExportFailed).isWorthReadingLater())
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
