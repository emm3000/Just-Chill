package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.feature.profile.replace.LandedCopy
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.Test
import kotlin.test.assertEquals

class EffectsAboutTheCopyTest {

    private val aDay: LocalDate = LocalDate(2026, Month.DECEMBER, 28)
    private val unreadable: DomainException = DomainException.DatabaseReadError(
        IllegalStateException("disk"),
        isDefect = true,
    )

    @Test
    fun `how a backup ended and which reads failed are not about the copy`() {
        val others: List<ProfileEffect> = listOf(
            ProfileEffect.Notify(ProfileMessage.BackupDone),
            ProfileEffect.Notify(ProfileMessage.BackupFailed(BackupFailureReason.entries.first())),
            ProfileEffect.ShowReadError(unreadable),
            ProfileEffect.ShowError(unreadable),
        )

        assertEquals(emptyList(), others.filter(ProfileEffect::isAboutTheCopy))
    }

    @Test
    fun `what the reader asked for while bringing the copy is about it`() {
        val asked: List<ProfileEffect> = listOf(
            ProfileEffect.PickCopy,
            ProfileEffect.ExportReady("copy.json", "{}"),
            ProfileEffect.Notify(ProfileMessage.ExportFailed),
            ProfileEffect.Notify(ProfileMessage.ImportFailed),
            ProfileEffect.Notify(ProfileMessage.ImportDone(LandedCopy(aDay, aDay, movements = 1, debts = 0))),
        )

        assertEquals(asked, asked.filter(ProfileEffect::isAboutTheCopy))
    }
}
