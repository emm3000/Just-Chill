package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BackupSentenceTest {

    @Test
    fun `a phone where the cloud backup is off says its data stays in it, whatever the session`() {
        val sessions: List<SessionUiState> =
            listOf(SessionUiState.Initializing, SessionUiState.SignedOut, SessionUiState.SignedIn("qa@example.com"))

        for (session: SessionUiState in sessions) {
            val state = ProfileUiState(session = session, backupRow = BackupRowUi.DisclosurePending)

            assertEquals(
                "Tu data no sale de este teléfono: si lo pierdes o lo cambias sin exportar, se va con él.",
                state.backupSentence,
                "$session",
            )
        }
    }

    @Test
    fun `a session still loading claims no backup state`() {
        val state: ProfileUiState = withCloudBackup(BackupRowUi.NeedsAccount, SessionUiState.Initializing)

        assertEquals("Cargando el estado de tu respaldo…", state.backupSentence)
    }

    @Test
    fun `a signed-in account whose state has not arrived is not asked to sign in`() {
        assertEquals("Cargando el estado de tu respaldo…", withCloudBackup(BackupRowUi.NeedsAccount).backupSentence)
    }

    @Test
    fun `a signed-out phone is told what is missing, not that a backup failed`() {
        val state: ProfileUiState = withCloudBackup(BackupRowUi.NeedsAccount, SessionUiState.SignedOut)

        assertEquals(
            "Tu data vive en este teléfono: inicia sesión para respaldarla en la nube.",
            state.backupSentence,
        )
    }

    @Test
    fun `a pending disclosure asks for the confirmation it lacks`() {
        assertEquals(
            "Falta tu confirmación para respaldar en esta cuenta.",
            withCloudBackup(BackupRowUi.DisclosurePending).backupSentence,
        )
    }

    @Test
    fun `a running backup says so`() {
        assertEquals("Estoy respaldando tu data en la nube…", withCloudBackup(BackupRowUi.BackingUp).backupSentence)
    }

    @Test
    fun `an account with no backup on record says the record is what is missing`() {
        assertEquals(
            "Aún no tengo registro de un respaldo de este teléfono en esta cuenta.",
            withCloudBackup(BackupRowUi.Never).backupSentence,
        )
    }

    @Test
    fun `an up to date backup says only its age`() {
        val sentenceByAge: Map<Int, String> = mapOf(
            0 to "Tu último respaldo es de hoy.",
            1 to "Tu último respaldo es de ayer.",
            2 to "Tu último respaldo es de hace 2 días.",
            41 to "Tu último respaldo es de hace 41 días.",
        )

        for ((days: Int, sentence: String) in sentenceByAge) {
            assertEquals(sentence, withCloudBackup(BackupRowUi.UpToDate(days)).backupSentence)
        }
    }

    @Test
    fun `a stale backup says what it is missing`() {
        assertEquals(
            "Tu último respaldo es de hace 4 días y hay cambios sin respaldar.",
            withCloudBackup(BackupRowUi.Stale(4)).backupSentence,
        )
    }

    @Test
    fun `a state that could not be read claims neither a backup nor its absence`() {
        assertEquals("No pude leer el estado de tu respaldo.", withCloudBackup(BackupRowUi.Unreadable).backupSentence)
    }

    @Test
    fun `every failure with no backup on record names its remedy`() {
        for (reason: BackupFailureReason? in everyReason) {
            assertEquals(
                "No pude respaldar y no tengo registro de otro: ${remedy(reason) ?: "intenta de nuevo"}.",
                withCloudBackup(BackupRowUi.Failed(reason, LastSnapshot.None)).backupSentence,
            )
        }
    }

    @Test
    fun `no sentence built from a missing record denies that a backup exists`() {
        val rowsWithoutRecord: List<BackupRowUi> =
            everyReason.map { reason -> BackupRowUi.Failed(reason, LastSnapshot.None) } + BackupRowUi.Never

        for (row: BackupRowUi in rowsWithoutRecord) {
            val sentence: String = withCloudBackup(row).backupSentence

            assertTrue("no tengo registro" in sentence, sentence)
            for (denial: String in listOf("no hay", "sin respaldo", "ningún", "nunca")) {
                assertFalse(denial in sentence.lowercase(), sentence)
            }
        }
    }

    @Test
    fun `every failure over a backup of unknown age says only that it failed`() {
        for (reason: BackupFailureReason? in everyReason) {
            assertEquals(
                "No pude respaldar: ${remedy(reason) ?: "intenta de nuevo"}.",
                withCloudBackup(BackupRowUi.Failed(reason, LastSnapshot.AgeUnknown)).backupSentence,
            )
        }
    }

    @Test
    fun `every failure over a dated backup keeps its age in sight, stale or not`() {
        for (reason: BackupFailureReason? in everyReason) {
            val ending: String = remedy(reason)?.let { action -> ": $action" }.orEmpty()
            for (isStale: Boolean in listOf(true, false)) {
                assertEquals(
                    "Tu último respaldo es de hace 5 días y no pude actualizarlo$ending.",
                    withCloudBackup(failed(reason, days = 5, isStale = isStale)).backupSentence,
                )
            }
        }
    }

    @Test
    fun `a phone where the cloud backup is off never warns about it`() {
        val pending = ProfileUiState(
            session = SessionUiState.SignedIn("qa@example.com"),
            backupRow = BackupRowUi.DisclosurePending,
        )

        assertEquals(BackupRowSeverity.Normal, pending.backupSeverity)
    }

    @Test
    fun `the callout warns as loud as the state it says`() {
        val severityByRow: Map<BackupRowUi, BackupRowSeverity> = mapOf(
            BackupRowUi.UpToDate(0) to BackupRowSeverity.Normal,
            BackupRowUi.Stale(4) to BackupRowSeverity.Warning,
            BackupRowUi.Failed(null, LastSnapshot.None) to BackupRowSeverity.Danger,
        )

        for ((row: BackupRowUi, severity: BackupRowSeverity) in severityByRow) {
            assertEquals(severity, withCloudBackup(row).backupSeverity)
        }
    }

    @Test
    fun `a healthy or merely pending row is drawn normally`() {
        assertEquals(BackupRowSeverity.Normal, BackupRowUi.NeedsAccount.severity())
        assertEquals(BackupRowSeverity.Normal, BackupRowUi.BackingUp.severity())
        assertEquals(BackupRowSeverity.Normal, BackupRowUi.UpToDate(0).severity())
        assertEquals(BackupRowSeverity.Normal, BackupRowUi.Never.severity())
    }

    @Test
    fun `a stale but not failing device stays amber, because it will self-heal`() {
        assertEquals(BackupRowSeverity.Warning, BackupRowUi.Stale(9).severity())
    }

    @Test
    fun `nothing backed up at all is the loud case`() {
        assertEquals(
            BackupRowSeverity.Danger,
            BackupRowUi.Failed(BackupFailureReason.Network, LastSnapshot.None).severity(),
        )
    }

    @Test
    fun `a failure over a stale snapshot escalates, a failure over a fresh one does not`() {
        assertEquals(
            BackupRowSeverity.Danger,
            failed(BackupFailureReason.Unauthorized, days = 30, isStale = true).severity(),
        )
        assertEquals(
            BackupRowSeverity.Warning,
            failed(BackupFailureReason.Unauthorized, days = 30, isStale = false).severity(),
            "A month-old snapshot of a ledger nobody has touched is complete — the age alone is not the rule.",
        )
        assertEquals(BackupRowSeverity.Warning, failed(BackupFailureReason.Network, days = 0).severity())
    }

    @Test
    fun `not knowing the age is not evidence the snapshot is old`() {
        assertEquals(BackupRowSeverity.Warning, BackupRowUi.Unreadable.severity())
        assertEquals(
            BackupRowSeverity.Warning,
            BackupRowUi.Failed(BackupFailureReason.Network, LastSnapshot.AgeUnknown).severity(),
        )
    }

    @Test
    fun `the disclosure names the whole ledger and the previous account, as ADR 009 requires`() {
        assertTrue("TODO" in BACKUP_DESTINATION_DISCLOSURE, BACKUP_DESTINATION_DISCLOSURE)
        assertTrue("a esta cuenta" in BACKUP_DESTINATION_DISCLOSURE, BACKUP_DESTINATION_DISCLOSURE)
        assertTrue("otra cuenta" in BACKUP_DESTINATION_DISCLOSURE, BACKUP_DESTINATION_DISCLOSURE)
        assertTrue("cerrar sesión no borra" in BACKUP_DESTINATION_DISCLOSURE, BACKUP_DESTINATION_DISCLOSURE)
        assertTrue(BACKUP_DESTINATION_DISCLOSURE_ACTION.isNotBlank())
    }

    @Test
    fun `a pending disclosure is amber, because the phone carries the fix`() {
        assertEquals(BackupRowSeverity.Warning, BackupRowUi.DisclosurePending.severity())
    }

    private fun failed(reason: BackupFailureReason?, days: Int, isStale: Boolean = false): BackupRowUi =
        BackupRowUi.Failed(reason, LastSnapshot.DaysAgo(days = days, isStale = isStale))

    private fun withCloudBackup(
        row: BackupRowUi,
        session: SessionUiState = SessionUiState.SignedIn("qa@example.com"),
    ): ProfileUiState = ProfileUiState(session = session, backupRow = row, isCloudBackupAvailable = true)

    private val everyReason: List<BackupFailureReason?> = BackupFailureReason.entries + null

    private fun remedy(reason: BackupFailureReason?): String? = when (reason) {
        BackupFailureReason.Network -> "revisa tu conexión"

        BackupFailureReason.Unauthorized -> "vuelve a iniciar sesión"

        BackupFailureReason.Busy,
        BackupFailureReason.Serialization,
        BackupFailureReason.Unverified,
        BackupFailureReason.RemoteRejected,
        BackupFailureReason.Unknown,
        BackupFailureReason.LocalDatabase,
        null,
        -> null
    }
}
