package com.emm.justchill.feature.profile.identity

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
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
class IdentityScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val signedIn = IdentityUiState(
        session = SessionUiState.SignedIn("ana@example.com"),
        isCloudBackupAvailable = true,
    )
    private val withoutTheCloud: IdentityUiState = signedIn.copy(isCloudBackupAvailable = false)
    private val asking: IdentityUiState = signedIn.copy(operation = IdentityOperation.Deletion())
    private val states: List<IdentityUiState> = listOf(
        signedIn,
        signedIn.copy(session = SessionUiState.SignedIn(email = null)),
        signedIn.copy(operation = IdentityOperation.SigningOut),
        asking,
        signedIn.copy(operation = IdentityOperation.Deletion(isRunning = true)),
        signedIn.copy(
            operation = IdentityOperation.Deletion(
                failure = "Tus copias ya no están en la nube, pero no pudimos eliminar tu cuenta. " +
                    "El servidor rechazó la operación — vuelve a intentar más tarde",
                failureCount = 1,
            ),
        ),
        withoutTheCloud,
        withoutTheCloud.copy(operation = IdentityOperation.SigningOut),
        withoutTheCloud.copy(operation = IdentityOperation.Deletion()),
        withoutTheCloud.copy(operation = IdentityOperation.Deletion(isRunning = true)),
        withoutTheCloud.copy(
            operation = IdentityOperation.Deletion(
                failure = "Empezamos a borrar lo que guarda tu cuenta y no terminamos. Tu cuenta no fue eliminada",
                failureCount = 1,
            ),
        ),
    )

    private var timesLeft: Int = 0
    private var asked: List<IdentityIntent> = emptyList()
    private var drawn: Pair<IdentityUiState, Boolean> by mutableStateOf(signedIn to true)

    @Test
    fun `no text is cut or broken on a small phone with large letters`() {
        render()

        for (state: IdentityUiState in states) {
            for (isDark: Boolean in listOf(true, false)) {
                draw(state, isDark)
                composeRule.assertEveryTextIsWhole("$state, dark: $isDark")
            }
        }
    }

    @Test
    fun `every row is whole at the largest font`() {
        render(fontScale = 2f)

        composeRule.assertEveryTextIsWhole("$signedIn at the largest font")
    }

    @Test
    fun `each row asks for its own thing`() {
        render()

        composeRule.onNode(hasText("Cerrar sesión") and hasClickAction()).performScrollTo().performClick()
        composeRule.onNode(hasText("Eliminar mi cuenta") and hasClickAction()).performScrollTo().performClick()

        assertEquals(listOf(IdentityIntent.SignOutClicked, IdentityIntent.DeleteClicked), asked)
    }

    @Test
    fun `signing out says that the copies stop`() {
        render()

        composeRule.onNodeWithText("Tus datos siguen aquí, pero ya no se copian").assertIsDisplayed()
    }

    @Test
    fun `deleting says that what is on the phone stays`() {
        render()
        draw(asking)

        composeRule.onNodeWithText(
            "Se borran de la nube y no se pueden recuperar. Lo que tienes en este teléfono se queda aquí.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Cancelar").assertIsDisplayed().performClick()

        assertEquals(listOf<IdentityIntent>(IdentityIntent.DeleteDismissed), asked)
    }

    @Test
    fun `where the cloud copy is on the account speaks of its copies`() {
        render()

        for (text: String in listOf("Solo sirve para tu copia", "También borra tus copias de la nube")) {
            composeRule.onNodeWithText(text).assertExists()
        }

        draw(asking)
        composeRule.onNodeWithText("¿Eliminar tu cuenta y tus copias?").assertIsDisplayed()
    }

    @Test
    fun `where the cloud copy is off the page speaks of the account`() {
        render()
        draw(withoutTheCloud)

        composeRule.onNodeWithText("La app ya no la necesita").assertExists()
        composeRule.onNodeWithText("Tus datos siguen en este teléfono").assertExists()
        composeRule.onNodeWithText("Borra tu correo y todo lo que guarda tu cuenta").assertExists()
    }

    @Test
    fun `where the cloud copy is off the question before deleting speaks of the account`() {
        render()
        draw(withoutTheCloud.copy(operation = IdentityOperation.Deletion()))

        composeRule.onNodeWithText("¿Eliminar tu cuenta?").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Se borra con todo lo que guarda y no se puede recuperar. Lo que tienes en este teléfono se queda aquí.",
        ).assertIsDisplayed()
    }

    @Test
    fun `where the cloud copy is off no state of the page says a word of a copy`() {
        render()

        for (state: IdentityUiState in states.filterNot(IdentityUiState::isCloudBackupAvailable)) {
            draw(state)
            for (word: String in listOf("copia", "nube")) {
                composeRule.onAllNodes(hasText(word, substring = true, ignoreCase = true)).assertCountEquals(0)
            }
        }
    }

    @Test
    fun `a sign-out under way shows in its row`() {
        render()
        draw(signedIn.copy(operation = IdentityOperation.SigningOut))

        composeRule.onNodeWithText("Cerrando sesión…").assertIsDisplayed()
        composeRule.onNodeWithText("Tus datos siguen aquí, pero ya no se copian").assertDoesNotExist()
    }

    @Test
    fun `a failed deletion can be answered without scrolling on a small phone with large letters`() {
        render()

        val failed: List<IdentityUiState> =
            states.filter { (it.operation as? IdentityOperation.Deletion)?.failure != null }
        for (state: IdentityUiState in failed) {
            draw(state)
            composeRule.onNodeWithText("Cancelar").assertIsDisplayed()
            composeRule.onNode(hasText("Eliminar mi cuenta") and hasClickAction() and hasAnyAncestor(isDialog()))
                .assertIsDisplayed()
        }
    }

    @Test
    fun `the way back waits for a sign-out under way`() {
        render()

        composeRule.onNodeWithContentDescription("Volver").performClick()
        assertEquals(1, timesLeft)

        draw(signedIn.copy(operation = IdentityOperation.SigningOut))
        composeRule.onNodeWithContentDescription("Volver").performClick()

        assertEquals(1, timesLeft)
    }

    private fun draw(state: IdentityUiState, isDark: Boolean = true) {
        drawn = state to isDark
        composeRule.waitForIdle()
    }

    private fun render(fontScale: Float = LARGE_FONT_SCALE) {
        RuntimeEnvironment.setFontScale(fontScale)
        composeRule.setContent {
            val [state: IdentityUiState, isDark: Boolean] = drawn
            key(drawn) {
                WithFontScale(fontScale, isDark) {
                    IdentityScreen(
                        state = state,
                        onBack = { timesLeft++ },
                        onIntent = { intent: IdentityIntent -> asked += intent },
                    )
                }
            }
        }
    }
}
