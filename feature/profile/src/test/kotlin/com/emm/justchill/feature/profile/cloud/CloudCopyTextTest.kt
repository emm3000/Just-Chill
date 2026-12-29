package com.emm.justchill.feature.profile.cloud

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CloudCopyTextTest {

    private val keptOfYesterday: EarlierCopy = EarlierCopy.Kept(momentOn(day = 26), isStale = false)

    @Test
    fun `a copy that is up to date ends with the rule of one phone`() {
        assertEquals(
            CloudCopyText(
                "Tu copia está al día",
                "La última es de hoy a las 9:12. Se hace sola cuando hay internet. " +
                    "En otro teléfono, entra con la misma cuenta y tráela. " +
                    "Anota en un solo teléfono: lo que anotes en otro no llega a este.",
            ),
            CloudCopyStatus.UpToDate(momentOn(day = 27), hasSomethingToCopy = true).toText(),
        )
    }

    @Test
    fun `a copy brought back says it is the one brought`() {
        assertEquals(
            CloudCopyText("Tu copia está al día", "Es la copia del 20 de diciembre, la que trajiste a este teléfono."),
            CloudCopyStatus.BroughtBack(momentOn(day = 20), hasSomethingToCopy = true).toText(),
        )
    }

    @Test
    fun `an old copy says how many days it has`() {
        val stale: CloudCopyStatus = CloudCopyStatus.Stale(momentOn(day = 15))

        assertEquals(
            CloudCopyText("Tu copia tiene 12 días", "Lo que anotaste después no está guardado en la nube."),
            stale.toText(),
        )
    }

    @Test
    fun `the notice of an old copy says from which day everything would be lost`() {
        assertEquals(
            CloudCopyText(
                "Tu copia tiene 12 días",
                "Si pierdes el teléfono, pierdes lo que anotaste desde el 15 de diciembre.",
            ),
            CloudCopyStatus.Stale(momentOn(day = 15)).toNoticeText(),
        )
    }

    @Test
    fun `a missing record never says that the cloud holds no copy`() {
        assertEquals("Falta una copia de este teléfono", CloudCopyStatus.NotMadeYet.toText().title)
        assertEquals(
            "No hay registro de otra copia. Revisa tu internet y vuelve a intentar.",
            CloudCopyStatus.Failed(BackupFailureReason.Network, EarlierCopy.NoRecord).toText().detail,
        )
    }

    @Test
    fun `a failure names the copy that is still there`() {
        assertEquals(
            "Tu copia anterior sigue ahí, es de ayer a las 9:12. Vuelve a intentar.",
            CloudCopyStatus.Failed(BackupFailureReason.Unknown, keptOfYesterday).toText().detail,
        )
    }

    @Test
    fun `a failure over an unread copy claims nothing about it`() {
        assertEquals(
            "Revisa tu internet y vuelve a intentar.",
            CloudCopyStatus.Failed(BackupFailureReason.Network, EarlierCopy.Unread).toText().detail,
        )
    }

    @Test
    fun `only an expired session asks to sign in again`() {
        val signInAgain: List<BackupFailureReason> = BackupFailureReason.entries.filter { reason ->
            "Cierra sesión y vuelve a entrar." in CloudCopyStatus.Failed(reason, keptOfYesterday).toText().detail
        }

        assertEquals(listOf(BackupFailureReason.Unauthorized), signInAgain)
    }

    @Test
    fun `the row says each state in one line`() {
        val lines: List<String> = everyCloudCopyStatus.map(CloudCopyStatus::toLine)

        assertEquals(
            listOf(
                "Viendo cómo está tu copia…",
                "Entra con tu cuenta para guardar una copia",
                "Falta tu permiso",
                "Tu cuenta ya tiene copias",
                "Subiendo tu copia…",
                "Todavía no hay nada que copiar",
                "Falta una copia de este teléfono",
                "No sabemos cómo está",
                "No se pudo subir",
                "No se pudo subir",
                "No se pudo subir",
                "No se pudo subir",
                "No se pudo subir",
                "No se pudo subir",
                "La última, hace 12 días",
                "La copia de este teléfono ya no está",
                "Otro teléfono guarda en tu cuenta",
                "Sin confirmar, la última es de hoy",
                "La última, hoy",
                "La última, hoy",
                "La que trajiste, de hace 7 días",
                "La que trajiste, de hace 7 días",
            ),
            lines,
        )
    }

    @Test
    fun `each state offers the one thing that moves it on`() {
        val actions: List<CloudCopyAction?> = everyCloudCopyStatus.map(CloudCopyStatus::action)

        assertEquals(
            listOf(
                null,
                CloudCopyAction.SignIn,
                CloudCopyAction.ReviewConsent,
                CloudCopyAction.DecideOnCopies,
                null,
                null,
                CloudCopyAction.MakeTheFirst,
                CloudCopyAction.ReadAgain,
                CloudCopyAction.UploadAgain,
                CloudCopyAction.OpenIdentity,
                CloudCopyAction.UploadAgain,
                CloudCopyAction.UploadAgain,
                CloudCopyAction.UploadAgain,
                CloudCopyAction.UploadAgain,
                CloudCopyAction.CatchUp,
                CloudCopyAction.DecideOnCopies,
                CloudCopyAction.DecideOnCopies,
                CloudCopyAction.MakeAnother,
                CloudCopyAction.MakeAnother,
                null,
                CloudCopyAction.MakeAnother,
                null,
            ),
            actions,
        )
    }

    @Test
    fun `a copy that waits for a decision promises no upload by itself`() {
        assertEquals(
            CloudCopyText(
                "Tu cuenta ya tiene copias",
                "Son de otro teléfono o de antes de instalar la app. La de aquí no se sube hasta que elijas.",
            ),
            CloudCopyStatus.AwaitingDecision.toText(),
        )
    }

    @Test
    fun `a copy that another phone took says the rule`() {
        assertEquals(
            CloudCopyText(
                "La copia de este teléfono ya no está",
                "Era de ayer a las 9:12. Otro teléfono guarda en tu cuenta y su copia tomó el lugar. " +
                    "Anota en un solo teléfono: lo que anotes en otro no llega a este.",
            ),
            CloudCopyStatus.TakenByAnotherPhone(momentOn(day = 26)).toText(),
        )
    }

    @Test
    fun `an account shared with another phone says the rule`() {
        assertEquals(
            CloudCopyText(
                "Otro teléfono guarda en tu cuenta",
                "La última copia que conoce este es de hoy a las 9:12, y la del otro puede tomar su lugar. " +
                    "Anota en un solo teléfono: lo que anotes en otro no llega a este.",
            ),
            CloudCopyStatus.SharedWithAnotherPhone(momentOn(day = 27)).toText(),
        )
    }

    @Test
    fun `a copy that could not be seen is neither up to date nor lost`() {
        assertEquals(
            CloudCopyText(
                "No pudimos ver tu copia en la nube",
                "La última que conoce este teléfono es de hoy a las 9:12. Se hace sola cuando hay internet.",
            ),
            CloudCopyStatus.NotConfirmed(momentOn(day = 27), hasSomethingToCopy = true).toText(),
        )
    }

    @Test
    fun `a failure does not say that a copy it could not see is still there`() {
        assertEquals(
            "Tu copia anterior es de ayer a las 9:12. Revisa tu internet y vuelve a intentar.",
            CloudCopyStatus.Failed(
                BackupFailureReason.Network,
                EarlierCopy.NotConfirmed(momentOn(day = 26), isStale = false),
            ).toText().detail,
        )
    }

    @Test
    fun `a copy over an untouched ledger offers no button, because the request would be refused in silence`() {
        assertNull(CloudCopyStatus.UpToDate(momentOn(day = 27), hasSomethingToCopy = false).action())
    }

    @Test
    fun `only what risks something is raised`() {
        val raised: Map<CloudCopySeverity, List<CloudCopyStatus>> =
            everyCloudCopyStatus.groupBy(CloudCopyStatus::severity)

        assertEquals(
            listOf(
                CloudCopyStatus.Failed(BackupFailureReason.Network, EarlierCopy.NoRecord),
                CloudCopyStatus.Failed(
                    BackupFailureReason.Network,
                    EarlierCopy.Kept(momentOn(day = 15), isStale = true),
                ),
                CloudCopyStatus.Failed(BackupFailureReason.Network, EarlierCopy.TakenByAnotherPhone),
            ),
            raised[CloudCopySeverity.Danger],
        )
        assertEquals(
            listOf(
                CloudCopyStatus.ConsentPending,
                CloudCopyStatus.AwaitingDecision,
                CloudCopyStatus.Unreadable,
                CloudCopyStatus.Failed(BackupFailureReason.Unauthorized, EarlierCopy.Unread),
                CloudCopyStatus.Failed(null, keptOfYesterday),
                CloudCopyStatus.Failed(
                    BackupFailureReason.Network,
                    EarlierCopy.NotConfirmed(momentOn(day = 26), isStale = false),
                ),
                CloudCopyStatus.Stale(momentOn(day = 15)),
                CloudCopyStatus.TakenByAnotherPhone(momentOn(day = 26)),
                CloudCopyStatus.SharedWithAnotherPhone(momentOn(day = 27)),
            ),
            raised[CloudCopySeverity.Warning],
        )
    }
}
