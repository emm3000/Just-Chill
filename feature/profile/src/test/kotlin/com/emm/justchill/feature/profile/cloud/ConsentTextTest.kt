package com.emm.justchill.feature.profile.cloud

import com.emm.justchill.feature.profile.identity.SessionUiState
import org.junit.Test
import kotlin.test.assertTrue

class ConsentTextTest {

    @Test
    fun `an account without an email is still named`() {
        assertTrue("se copia a tu cuenta," in consentText(SessionUiState.SignedIn(email = null)))
    }
}
