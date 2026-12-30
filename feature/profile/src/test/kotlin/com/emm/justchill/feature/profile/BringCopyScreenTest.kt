package com.emm.justchill.feature.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = SMALL_PHONE)
class BringCopyScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var pressed: List<String> = emptyList()
    private var isCloudBackupAvailable: Boolean by mutableStateOf(true)
    private var isFileOnItsWay: Boolean by mutableStateOf(false)
    private var isBringing: Boolean by mutableStateOf(false)
    private var isDark: Boolean by mutableStateOf(true)

    @Test
    fun `no text is cut or broken on a small phone with large letters`() {
        render()

        for (isPageBringing: Boolean in listOf(false, true)) {
            for (isPageDark: Boolean in listOf(true, false)) {
                isBringing = isPageBringing
                isDark = isPageDark
                composeRule.waitForIdle()
                composeRule.assertEveryTextIsWhole("bringing: $isPageBringing, dark: $isPageDark")
            }
        }
    }

    @Test
    fun `each source opens its own way`() {
        render()

        composeRule.onNodeWithText("Desde tu cuenta").performClick()
        composeRule.onNodeWithText("Desde un archivo").performClick()

        assertEquals(listOf("account", "file"), pressed)
    }

    @Test
    fun `no source can be chosen while a copy comes`() {
        render()
        assertSourcesThatOpen(2)

        isFileOnItsWay = true
        assertNoSourceOpens()

        isFileOnItsWay = false
        assertSourcesThatOpen(2)

        isBringing = true
        assertNoSourceOpens()
    }

    private fun assertNoSourceOpens() {
        composeRule.onNodeWithText("Trayendo tu copia…").assertExists()
        assertSourcesThatOpen(0)
    }

    private fun assertSourcesThatOpen(count: Int) {
        composeRule.onAllNodes(hasText("Desde", substring = true) and hasClickAction()).assertCountEquals(count)
    }

    @Test
    fun `without the cloud copy a file is the only source and nothing speaks of the account`() {
        isCloudBackupAvailable = false

        render()

        composeRule.onNodeWithText("Desde un archivo").assertExists()
        composeRule.onNodeWithText("Desde tu cuenta").assertDoesNotExist()
        composeRule.onNodeWithText("Las copias que se guardan solas").assertDoesNotExist()
    }

    private fun render() {
        RuntimeEnvironment.setFontScale(LARGE_FONT_SCALE)
        composeRule.setContent {
            key(isDark) {
                WithFontScale(LARGE_FONT_SCALE, isDark) {
                    BringCopyScreen(
                        state = BringCopyUiState(
                            isCloudBackupAvailable = isCloudBackupAvailable,
                            isBringing = isBringing,
                        ),
                        isFileOnItsWay = isFileOnItsWay,
                        onBack = { pressed += "back" },
                        onFromIdentityClick = { pressed += "account" },
                        onFromFileClick = { pressed += "file" },
                        onUpdateAppClick = {},
                        onIntent = {},
                    )
                }
            }
        }
    }
}
