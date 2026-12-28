package com.emm.justchill.feature.auth

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AuthUiTextTest {

    @Test
    fun `the sign-in form asks to sign in and offers the sign-up`() {
        val signIn: AuthUiState.Form = AuthUiState.Form(mode = AuthMode.SignIn)

        assertEquals("Entra a tu cuenta", signIn.heading)
        assertEquals("Entrar", signIn.submitLabel)
        assertEquals("No tengo cuenta", signIn.toggleLabel)
    }

    @Test
    fun `the sign-up form asks to create the account and offers the sign-in`() {
        val signUp: AuthUiState.Form = AuthUiState.Form(mode = AuthMode.SignUp)

        assertEquals("Crea tu cuenta", signUp.heading)
        assertEquals("Crear cuenta", signUp.submitLabel)
        assertEquals("Ya tengo cuenta", signUp.toggleLabel)
    }

    @Test
    fun `an email submit names the call in flight`() {
        assertEquals(
            "Entrando…",
            AuthUiState.Form(mode = AuthMode.SignIn, submitting = Submitting.Email).submitLabel,
        )
        assertEquals(
            "Creando…",
            AuthUiState.Form(mode = AuthMode.SignUp, submitting = Submitting.Email).submitLabel,
        )
    }

    @Test
    fun `the form takes a submit only while nothing is submitting`() {
        val idle: AuthUiState.Form = AuthUiState.Form(submitting = Submitting.None)
        val byEmail: AuthUiState.Form = AuthUiState.Form(submitting = Submitting.Email)
        val byGoogle: AuthUiState.Form = AuthUiState.Form(submitting = Submitting.Google)

        assertTrue(idle.isIdle)
        assertFalse(byEmail.isIdle)
        assertFalse(byGoogle.isIdle)
        assertFalse(idle.isSubmittingEmail)
        assertTrue(byEmail.isSubmittingEmail)
        assertFalse(byGoogle.isSubmittingEmail)
    }

    @Test
    fun `the resend link rests during the call and the cooldown`() {
        val ready: AuthUiState.CheckEmail = AuthUiState.CheckEmail(email = "qa@example.com")
        val resending: AuthUiState.CheckEmail = ready.copy(isResending = true)
        val coolingDown: AuthUiState.CheckEmail = ready.copy(canResend = false)

        assertTrue(ready.isResendEnabled)
        assertFalse(resending.isResendEnabled)
        assertFalse(coolingDown.isResendEnabled)
        assertEquals("Enviar otra vez", ready.resendLabel)
        assertEquals("Enviando…", resending.resendLabel)
        assertEquals("Enviar otra vez", coolingDown.resendLabel)
    }
}
