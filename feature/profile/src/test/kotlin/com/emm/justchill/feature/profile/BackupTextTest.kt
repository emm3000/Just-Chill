package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BackupTextTest {

    @Test
    fun `a session still loading claims no backup state`() {
        val state: ProfileUiState = withCloudBackup(BackupRowUi.NeedsAccount, SessionUiState.Initializing)

        assertEquals(BackupText("Viendo cómo está tu copia…", "Un momento."), state.backupText)
        assertEquals("Viendo cómo está tu copia…", state.backupLine)
    }

    @Test
    fun `a signed-in account whose state has not arrived is not asked to sign in`() {
        assertEquals("Viendo cómo está tu copia…", withCloudBackup(BackupRowUi.NeedsAccount).backupLine)
    }

    @Test
    fun `a signed-out phone is told what is missing, not that a backup failed`() {
        val state: ProfileUiState = withCloudBackup(BackupRowUi.NeedsAccount, SessionUiState.SignedOut)

        assertEquals("Entra con tu cuenta para guardar una copia", state.backupLine)
    }

    @Test
    fun `every state has its short line in the row`() {
        val lineByRow: Map<BackupRowUi, String> = mapOf(
            BackupRowUi.DisclosurePending to "Falta tu permiso",
            BackupRowUi.BackingUp to "Subiendo tu copia…",
            BackupRowUi.Never to "No tenemos registro de una copia",
            BackupRowUi.Unreadable to "No sabemos cómo está",
            BackupRowUi.Failed(BackupFailureReason.Network, LastSnapshot.None) to "No se pudo subir",
            BackupRowUi.Stale(12) to "La última, hace 12 días",
            BackupRowUi.UpToDate(0) to "La última, hoy",
            BackupRowUi.UpToDate(1) to "La última, ayer",
            BackupRowUi.UpToDate(2) to "La última, hace 2 días",
        )

        for ((row: BackupRowUi, line: String) in lineByRow) {
            assertEquals(line, withCloudBackup(row).backupLine)
        }
    }

    @Test
    fun `a pending disclosure says that nothing goes up before the permission`() {
        assertEquals(
            BackupText("Falta tu permiso", "Antes de subir nada te decimos dónde queda."),
            withCloudBackup(BackupRowUi.DisclosurePending).backupText,
        )
    }

    @Test
    fun `an up to date backup says only its age`() {
        val titleByAge: Map<Int, String> = mapOf(
            0 to "Tu última copia es de hoy",
            1 to "Tu última copia es de ayer",
            2 to "Tu última copia es de hace 2 días",
            41 to "Tu última copia es de hace 41 días",
        )

        for ((days: Int, title: String) in titleByAge) {
            assertEquals(title, withCloudBackup(BackupRowUi.UpToDate(days)).backupText.title)
        }
    }

    @Test
    fun `a stale backup says what would be lost`() {
        assertEquals(
            BackupText("Tu copia tiene 12 días", "Si pierdes el teléfono, pierdes lo que anotaste después."),
            withCloudBackup(BackupRowUi.Stale(12)).backupText,
        )
    }

    @Test
    fun `a state that could not be read claims neither a backup nor its absence`() {
        assertEquals(
            BackupText("No sabemos cómo está", "No pudimos leer el estado de tu copia."),
            withCloudBackup(BackupRowUi.Unreadable).backupText,
        )
    }

    @Test
    fun `every failure names its remedy after what is known of the last backup`() {
        val openingBySnapshot: Map<LastSnapshot, String> = mapOf(
            LastSnapshot.None to "No tenemos registro de otra copia. ",
            LastSnapshot.AgeUnknown to "",
            LastSnapshot.DaysAgo(days = 5, isStale = true) to "Tu última copia es de hace 5 días. ",
            LastSnapshot.DaysAgo(days = 5, isStale = false) to "Tu última copia es de hace 5 días. ",
        )

        for (reason: BackupFailureReason? in BackupFailureReason.entries + null) {
            for ((snapshot: LastSnapshot, opening: String) in openingBySnapshot) {
                assertEquals(
                    BackupText("No se pudo subir", "$opening${remedy(reason)}"),
                    withCloudBackup(BackupRowUi.Failed(reason, snapshot)).backupText,
                )
            }
        }
    }

    @Test
    fun `no text built from a missing record denies that a backup exists`() {
        val rowsWithoutRecord: List<BackupRowUi> = listOf(
            BackupRowUi.Never,
            BackupRowUi.Failed(BackupFailureReason.Network, LastSnapshot.None),
        )

        for (row: BackupRowUi in rowsWithoutRecord) {
            val text: BackupText = withCloudBackup(row).backupText
            val said: String = "${text.title}. ${text.detail}"

            assertTrue("No tenemos registro" in said, said)
            for (denial: String in listOf("no hay", "sin copia", "ningun", "nunca")) {
                assertFalse(denial in said.lowercase(), said)
            }
        }
    }

    @Test
    fun `the sheet asks for the permission with the whole disclosure`() {
        assertEquals(
            listOf("Antes de subir nada te decimos dónde queda.", BACKUP_DESTINATION_DISCLOSURE),
            withCloudBackup(BackupRowUi.DisclosurePending).backupSheetParagraphs,
        )
    }

    @Test
    fun `the sheet says nothing of the permission once it was given`() {
        assertEquals(
            listOf("Está guardada en tu cuenta."),
            withCloudBackup(BackupRowUi.UpToDate(0)).backupSheetParagraphs,
        )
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
    fun `the notice warns as loud as the state it says`() {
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

    private fun remedy(reason: BackupFailureReason?): String = when (reason) {
        BackupFailureReason.Network -> "Revisa tu internet y vuelve a intentar."

        BackupFailureReason.Unauthorized -> "Cierra sesión y vuelve a entrar."

        BackupFailureReason.Busy,
        BackupFailureReason.Serialization,
        BackupFailureReason.Unverified,
        BackupFailureReason.RemoteRejected,
        BackupFailureReason.Unknown,
        BackupFailureReason.LocalDatabase,
        null,
        -> "Vuelve a intentar."
    }
}
