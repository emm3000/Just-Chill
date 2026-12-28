package com.emm.justchill.feature.profile.privacy

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.feature.profile.LARGE_FONT_SCALE
import com.emm.justchill.feature.profile.SMALL_PHONE
import com.emm.justchill.feature.profile.WithFontScale
import com.emm.justchill.feature.profile.assertEveryTextIsWhole
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals

private const val LAST_NOTE: String = "no podemos recuperar lo que anotaste"
private const val FULL_POLICY: String = "Leer la política completa"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = SMALL_PHONE)
class PrivacyPolicyScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var pressed: List<String> = emptyList()
    private var isDark: Boolean by mutableStateOf(true)
    private var isCloudBackupAvailable: Boolean by mutableStateOf(true)

    @Test
    fun `the last note can be reached at the largest font`() {
        render(fontScale = 2f)

        composeRule.onNodeWithText(LAST_NOTE, substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `the way back stays on screen while the text scrolls`() {
        render(fontScale = 2f)
        composeRule.onNodeWithText(LAST_NOTE, substring = true).performScrollTo()

        composeRule.onNodeWithContentDescription("Volver").assertIsDisplayed().performClick()

        assertEquals(listOf("back"), pressed)
    }

    @Test
    fun `the full policy is offered without scrolling at the largest font`() {
        render(fontScale = 2f)

        composeRule.onNodeWithText(FULL_POLICY).assertIsDisplayed().performClick()

        assertEquals(listOf("policy"), pressed)
    }

    @Test
    fun `no text is cut or broken on a small phone with large letters`() {
        render(LARGE_FONT_SCALE)

        for (cloud: Boolean in listOf(true, false)) {
            for (dark: Boolean in listOf(true, false)) {
                isCloudBackupAvailable = cloud
                isDark = dark
                composeRule.waitForIdle()

                composeRule.assertEveryTextIsWhole("cloud: $cloud, dark: $dark")
            }
        }
    }

    private fun render(fontScale: Float) {
        composeRule.setContent {
            WithFontScale(fontScale, isDark) {
                PrivacyPolicyScreen(
                    isCloudBackupAvailable = isCloudBackupAvailable,
                    onBack = { pressed += "back" },
                    onFullPolicyClick = { pressed += "policy" },
                )
            }
        }
    }
}
