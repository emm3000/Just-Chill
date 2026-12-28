package com.emm.justchill.shell

import android.content.Intent
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.auth.AuthUser
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.testing.FakeBackupAvailability
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

private const val LONGER_THAN_A_DOUBLE_TAP_MILLIS: Long = 1_000L

private class UnconfirmedSignUpRepository : AuthRepository by HeldSignInRepository() {
    override suspend fun signUp(email: String, password: String): AuthUser? = null
}

@RunWith(RobolectricTestRunner::class)
class EmailAppDoubleTapTest {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(
        overrides = module {
            factory<AuthRepository> { UnconfirmedSignUpRepository() }
            factory<BackupAvailability> { FakeBackupAvailability(isAvailable = true) }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val phone: PausableHost = PausableHost()
    private val emailButton: SemanticsMatcher = button("Abrir mi correo")

    @Test
    fun `the email button tapped twice opens the email app once`() {
        signUpWithAnUnconfirmedEmail()

        composeRule.tapTwiceAcrossAPause(phone, emailButton)

        assertEquals(listOf<String?>(Intent.ACTION_MAIN), takeOpenedScreens())
    }

    private fun signUpWithAnUnconfirmedEmail() {
        composeRule.runOnUiThread(phone::resume)
        composeRule.setContent { phone.Content(host.app) }
        composeRule.tab("Más").performClick()
        composeRule.onNode(button("Copia en la nube")).performScrollTo().performClick()
        composeRule.tapOnceDrawn(button("No tengo cuenta"))
        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput("ana@example.com")
        composeRule.onAllNodes(hasSetTextAction())[1].performTextInput("clave-segura-1")
        composeRule.onNode(button("Crear cuenta")).performClick()
        composeRule.waitUntilDrawn(emailButton)
        composeRule.mainClock.advanceTimeBy(LONGER_THAN_A_DOUBLE_TAP_MILLIS)
        composeRule.waitForIdle()
    }

    private fun button(label: String): SemanticsMatcher = hasText(label) and hasClickAction()
}
