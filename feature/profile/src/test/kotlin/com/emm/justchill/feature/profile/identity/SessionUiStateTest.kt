package com.emm.justchill.feature.profile.identity

import com.emm.justchill.core.domain.auth.AuthUser
import com.emm.justchill.core.domain.auth.SessionStatus
import org.junit.Test
import kotlin.test.assertEquals

class SessionUiStateTest {

    @Test
    fun `an account is named by its email`() {
        assertEquals("ana@example.com", ana.toSessionUiState().identityLabel)
    }

    @Test
    fun `an account without an email is still named`() {
        val noEmail: SessionStatus = SessionStatus.Authenticated(AuthUser(userId = "ana", email = null))

        assertEquals("Tu cuenta", noEmail.toSessionUiState().identityLabel)
    }
}
