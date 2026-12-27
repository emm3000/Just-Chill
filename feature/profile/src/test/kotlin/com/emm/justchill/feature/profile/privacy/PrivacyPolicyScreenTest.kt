package com.emm.justchill.feature.profile.privacy

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PrivacyPolicyScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var exits: Int = 0

    @Test
    fun `the last paragraph can be reached at the largest font`() {
        render(fontScale = 2f)

        composeRule.onNodeWithText("¿Quieres borrar tu cuenta", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `the way back stays on screen while the text scrolls`() {
        render(fontScale = 2f)
        composeRule.onNodeWithText("¿Quieres borrar tu cuenta", substring = true).performScrollTo()

        composeRule.onNodeWithContentDescription("Volver").assertIsDisplayed().performClick()

        assertEquals(1, exits)
    }

    private fun render(fontScale: Float) {
        composeRule.setContent {
            val density: Density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                EmmTheme { PrivacyPolicyScreen(onBack = { exits++ }, modifier = Modifier.size(360.dp, 480.dp)) }
            }
        }
    }
}
