package com.emm.justchill.core.presentation.error

import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.shared.error.ValidationCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DomainExceptionExtTest {

    private val diagnosticMessage = "Name cannot be empty"

    @Test
    fun `every validation code maps to a non-blank message`() {
        ValidationCode.entries.forEach { code ->
            val message: String = DomainException.ValidationError(diagnosticMessage, code).toUserMessage()
            assertTrue(message.isNotBlank(), "ValidationCode.$code has no user-facing message")
        }
    }

    @Test
    fun `no validation code echoes the diagnostic message`() {
        ValidationCode.entries.forEach { code ->
            val message: String = DomainException.ValidationError(diagnosticMessage, code).toUserMessage()
            assertFalse(
                message == diagnosticMessage,
                "ValidationCode.$code leaks the English diagnostic message to the user",
            )
        }
    }

    @Test
    fun `every code except Unspecified has its own message`() {
        val specified: List<ValidationCode> = ValidationCode.entries - ValidationCode.Unspecified
        val messages: List<String> = specified.map {
            DomainException.ValidationError(
                diagnosticMessage,
                it,
            ).toUserMessage()
        }
        assertEquals(specified.size, messages.toSet().size, "two validation codes share the same message: $messages")
    }

    @Test
    fun `the last account says what to do before deleting it`() {
        assertEquals(
            "Es tu única cuenta. Crea otra antes de eliminar esta",
            ValidationCode.LastAccount.toUserMessage(),
        )
    }

    @Test
    fun `a repeated name says that an account already has it`() {
        assertEquals("Ya tienes una cuenta con ese nombre", ValidationCode.AccountNameTaken.toUserMessage())
    }

    @Test
    fun `loans that changed while the payment was typed send back to where it goes`() {
        assertEquals(
            "Las deudas cambiaron mientras anotabas. Revisa a dónde va el pago",
            ValidationCode.LoansChangedMeanwhile.toUserMessage(),
        )
    }

    @Test
    fun `a refused undo says that things changed`() {
        assertEquals(
            "Esto cambió después. Ya no se puede deshacer",
            DomainException.UndoRefused("Loan").toUserMessage(),
        )
    }

    @Test
    fun `an untagged validation error falls back to the generic message`() {
        val untagged = DomainException.ValidationError(diagnosticMessage)
        val explicit = DomainException.ValidationError(diagnosticMessage, ValidationCode.Unspecified)
        assertEquals(explicit.toUserMessage(), untagged.toUserMessage())
    }

    @Test
    fun `a rejected request never shows the user the HTTP status it carries`() {
        val rejected = DomainException.RemoteRejected(
            "Snapshot backup failed. The server answered HTTP 413: payload too large.",
            statusCode = 413,
            cause = RuntimeException("rest"),
        )
        val message: String = rejected.toUserMessage()

        assertTrue(message.isNotBlank())
        assertFalse(message.contains("413"), "the status code is diagnosis, not user-facing copy: $message")
    }

    @Test
    fun `password length message states the actual minimum`() {
        val message: String = DomainException.ValidationError(
            diagnosticMessage,
            ValidationCode.PasswordTooShort,
        ).toUserMessage()
        assertTrue(message.contains("8"), "expected the minimum length in the message, got: $message")
    }

    @Test
    fun `a failed read says the data could not be read`() {
        val unreadable: DomainException = DomainException.DatabaseReadError(
            RuntimeException("disk I/O error"),
            isDefect = true,
        )

        assertEquals("No pudimos leer tu data", unreadable.toUserMessage())
    }

    @Test
    fun `a failed write says the data was not saved`() {
        val unwritable: DomainException = DomainException.DatabaseError(RuntimeException("disk full"), isDefect = false)

        assertEquals("Hubo un problema guardando tu data", unwritable.toUserMessage())
    }
}
