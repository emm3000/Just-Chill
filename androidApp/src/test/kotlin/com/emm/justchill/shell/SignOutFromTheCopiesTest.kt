package com.emm.justchill.shell

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshots
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeCloudSnapshots
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private const val SIGNED_OUT: String = "Sesión cerrada. Tus datos siguen en este teléfono."

@RunWith(RobolectricTestRunner::class)
class SignOutFromTheCopiesTest {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(
        overrides = module {
            factory<AuthRepository> { SignedInAuthRepository() }
            factory<BackupAvailability> { FakeBackupAvailability(isAvailable = true) }
            factory<CloudSnapshots> { FakeCloudSnapshots(emptyList()) }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `signing out to change the account is told on the page of the copies`() {
        openTheCopies()
        composeRule.tapOnceDrawn(hasText("Cambiar de cuenta") and hasClickAction())

        composeRule.tapOnceDrawn(hasText("Cerrar sesión") and hasClickAction())

        composeRule.waitUntilDrawn(hasText(SIGNED_OUT))
        composeRule.onNodeWithText(SIGNED_OUT).assertIsDisplayed()
        composeRule.onNodeWithText("Elige una copia").assertIsDisplayed()
    }

    private fun openTheCopies() {
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.openAjustes()
        composeRule.onNodeWithText("Traer una copia").performScrollTo().performClick()
        composeRule.tapOnceDrawn(hasText("Desde tu cuenta"))
    }
}
