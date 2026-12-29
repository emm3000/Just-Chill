package com.emm.justchill.feature.auth

import kotlin.test.Test
import kotlin.test.assertFalse

private const val EMAIL: String = "ana@example.com"
private const val PASSWORD: String = "clave-segura-1"

class AuthPrivateTextTest {

    @Test
    fun `an intent is printed without what was typed`() {
        val typed: List<AuthIntent> = listOf(
            AuthIntent.EmailChanged(EMAIL),
            AuthIntent.PasswordChanged(PASSWORD),
            AuthIntent.Submit(EMAIL, PASSWORD),
        )

        typed.forEach(::assertPrintsNothingPrivate)
    }

    @Test
    fun `a state is printed without what was typed`() {
        val states: List<AuthUiState> = listOf(
            AuthUiState.Form(email = EMAIL, password = PASSWORD),
            AuthUiState.CheckEmail(email = EMAIL),
        )

        states.forEach(::assertPrintsNothingPrivate)
    }

    private fun assertPrintsNothingPrivate(value: Any) {
        val printed: String = value.toString()

        assertFalse(EMAIL in printed || PASSWORD in printed, printed)
    }
}
