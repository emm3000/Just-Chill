package com.emm.justchill.feature.profile.cloud

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.feature.profile.LARGE_FONT_SCALE
import com.emm.justchill.feature.profile.SMALL_PHONE
import com.emm.justchill.feature.profile.WithFontScale
import com.emm.justchill.feature.profile.assertEveryTextIsWhole
import com.emm.justchill.feature.profile.identity.SessionUiState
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
class CloudCopyScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var pressed: List<String> = emptyList()
    private var drawn: Pair<CloudCopyUiState, Boolean> by mutableStateOf(pageOf(CloudCopyStatus.Loading) to true)

    @Test
    fun `no text is cut or broken on a small phone with large letters`() {
        val asking: CloudCopyUiState = pageOf(CloudCopyStatus.ConsentPending).copy(isAskingConsent = true)
        render()

        for (state: CloudCopyUiState in everyCloudCopyStatus.map(::pageOf) + asking) {
            for (isDark: Boolean in listOf(true, false)) {
                draw(state, isDark)
                composeRule.assertEveryTextIsWhole("$state, dark: $isDark")
            }
        }
    }

    @Test
    fun `where the copy stays is whole at the largest font`() {
        render(fontScale = 2f)
        draw(pageOf(CloudCopyStatus.Uploading))

        composeRule.onNodeWithText("Dónde queda").assertExists()
        composeRule.assertEveryTextIsWhole("the destination at the largest font")
    }

    @Test
    fun `the button of each state stays in sight on a small phone with large letters`() {
        render()

        for (status: CloudCopyStatus in everyCloudCopyStatus) {
            val label: String = status.action()?.label ?: continue
            draw(pageOf(status))

            composeRule.onNode(hasText(label) and hasClickAction()).assertIsDisplayed()
        }
    }

    @Test
    fun `the button asks for what its state needs`() {
        render()
        draw(pageOf(CloudCopyStatus.UpToDate(momentOn(day = 27), hasSomethingToCopy = true)))

        composeRule.onNodeWithText("Hacer una copia ahora").performClick()

        assertEquals(listOf("MakeAnother"), pressed)
    }

    @Test
    fun `with nothing to copy there is no button`() {
        render()
        draw(pageOf(CloudCopyStatus.UpToDate(momentOn(day = 27), hasSomethingToCopy = false)))

        composeRule.onNodeWithText("Tu copia está al día").assertIsDisplayed()
        composeRule.onNodeWithText("Hacer una copia ahora").assertDoesNotExist()
    }

    @Test
    fun `the page names the account that opens the copy`() {
        render()
        draw(pageOf(CloudCopyStatus.UpToDate(momentOn(day = 27), hasSomethingToCopy = true)))

        composeRule.onNodeWithText("Dónde queda").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("ana@example.com").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `before the consent the page names no destination`() {
        render()
        draw(pageOf(CloudCopyStatus.ConsentPending))

        composeRule.onNodeWithText("Falta tu permiso").assertIsDisplayed()
        composeRule.onNodeWithText("Dónde queda").assertDoesNotExist()
    }

    @Test
    fun `the consent says where everything goes before asking`() {
        render()
        draw(pageOf(CloudCopyStatus.ConsentPending).copy(isAskingConsent = true))

        composeRule.onNodeWithText(
            "Todo lo que hay en este teléfono se copia a ana@example.com, también lo que anotaste con otra cuenta. " +
                "Cerrar sesión no borra nada de aquí.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Entendido, hacer la copia").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Ahora no").assertIsDisplayed().performClick()

        assertEquals(listOf("give", "postpone"), pressed)
    }

    private fun draw(state: CloudCopyUiState, isDark: Boolean = true) {
        drawn = state to isDark
        composeRule.waitForIdle()
    }

    private fun render(fontScale: Float = LARGE_FONT_SCALE) {
        RuntimeEnvironment.setFontScale(fontScale)
        composeRule.setContent {
            val [state: CloudCopyUiState, isDark: Boolean] = drawn
            key(drawn) {
                WithFontScale(fontScale, isDark) {
                    CloudCopyScreen(
                        state = state,
                        onBack = {},
                        onAction = { action: CloudCopyAction -> pressed += action.name },
                        onConsentGive = { pressed += "give" },
                        onConsentPostpone = { pressed += "postpone" },
                    )
                }
            }
        }
    }

    private fun pageOf(status: CloudCopyStatus): CloudCopyUiState = CloudCopyUiState(
        session = if (status == CloudCopyStatus.NeedsAccount) {
            SessionUiState.SignedOut
        } else {
            SessionUiState.SignedIn("ana@example.com")
        },
        status = status,
    )
}
