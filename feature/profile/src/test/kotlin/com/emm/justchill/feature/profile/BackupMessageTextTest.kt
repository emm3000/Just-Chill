package com.emm.justchill.feature.profile

import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BackupMessageTextTest {

    @Test
    fun `each failure reason says what happened in its own words`() {
        assertEquals(
            "No pudimos armar tu copia. Es una falla de la app, no tuya.",
            failedText(BackupFailureReason.Serialization),
        )
        assertEquals(
            "No llegamos a la nube. Revisa tu internet y vuelve a intentar.",
            failedText(BackupFailureReason.Network),
        )
        assertEquals(
            "La nube no aceptó tu copia. La app vuelve a intentar más tarde.",
            failedText(BackupFailureReason.RemoteRejected),
        )
        assertEquals(
            "Tu sesión venció. Cierra sesión y vuelve a entrar para hacer la copia.",
            failedText(BackupFailureReason.Unauthorized),
        )
        assertEquals(
            "Hay otra operación en curso. Tu copia se hace sola después.",
            failedText(BackupFailureReason.Busy),
        )
        assertEquals(
            "Tu copia no llegó completa y la descartamos. La app vuelve a intentar sola.",
            failedText(BackupFailureReason.Unverified),
        )
        assertEquals(
            "No pudimos leer lo que hay en este teléfono para copiarlo.",
            failedText(BackupFailureReason.LocalDatabase),
        )
        assertEquals(
            "No se pudo hacer la copia. No es algo que hayas hecho mal.",
            failedText(BackupFailureReason.Unknown),
        )
    }

    @Test
    fun `no two failure reasons share a sentence`() {
        val byReason: Map<BackupFailureReason, String> = BackupFailureReason.entries.associateWith(::failedText)

        assertEquals(
            byReason.size,
            byReason.values.toSet().size,
            "two reasons render the same sentence, so the user cannot tell them apart: $byReason",
        )
    }

    @Test
    fun `a failure never shows the user the reason's internal name`() {
        BackupFailureReason.entries.forEach { reason ->
            val shown: String = failedText(reason)
            assertTrue(shown.isNotBlank(), "$reason renders nothing")
            assertFalse(shown.contains(reason.name), "$reason leaks its enum name to the user: $shown")
        }
    }
}

private fun failedText(reason: BackupFailureReason): String = ProfileMessage.BackupFailed(reason).toText()
