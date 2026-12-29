package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.testing.FakeBackupAvailability
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private const val QUICK_MILLIS: Long = 100L

@RunWith(RobolectricTestRunner::class)
class TwoTapsOnTheSignInTest {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(
        overrides = module { factory<BackupAvailability> { FakeBackupAvailability(isAvailable = true) } },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val showPassword: SemanticsMatcher = hasContentDescription("Mostrar la contraseña")

    @Test
    fun `two quick taps on the eye of the password hide it again`() {
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.openAjustes()
        composeRule.onNode(hasText("Copia en la nube") and hasClickAction()).performScrollTo().performClick()
        composeRule.waitUntilDrawn(showPassword)

        composeRule.tapTheSameSpot(showPassword, taps = 2, gapMillis = QUICK_MILLIS)

        composeRule.onNode(showPassword).assertIsDisplayed()
    }
}
