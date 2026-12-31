package com.emm.justchill.feature.profile.drive

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.domain.shared.backup.DriveCopyFailure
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

private const val LAST_COPY: String = "30 dic, 21:40"
private const val COPY_NOW: String = "Guardar ahora"
private const val CONNECT: String = "Conectar Google"
private const val WHEN_COPIES_GO_UP: String = "Se guardan solos cuando sales de la app y hay internet."

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = SMALL_PHONE)
class DriveCopyScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val sent: MutableList<DriveCopyIntent> = mutableListOf()
    private val upToDate = DriveCopyPage.Waiting(LAST_COPY, isUpToDate = true, failure = null)
    private var state: DriveCopyUiState by mutableStateOf(DriveCopyUiState(DriveCopyPage.Off))
    private var isDark: Boolean by mutableStateOf(true)

    @Test
    fun `no text is cut or broken on a small phone with large letters`() {
        render()
        val failed: List<DriveCopyPage> = DriveCopyFailure.entries.flatMap { failure: DriveCopyFailure ->
            listOf(true, false).map { isUpToDate: Boolean -> upToDate.copy(isUpToDate = isUpToDate, failure = failure) }
        }
        val pages: List<DriveCopyPage> = failed + listOf(
            DriveCopyPage.Off,
            DriveCopyPage.Unreadable,
            DriveCopyPage.NothingToKeep(lastCopy = null),
            DriveCopyPage.Copying(LAST_COPY),
            DriveCopyPage.Waiting(lastCopy = null, isUpToDate = false, failure = null),
            upToDate,
        )
        val questions: List<DriveCopyUiState> = listOf(null, "No terminamos: las que faltan siguen en tu Drive.")
            .map { failure: String? -> DriveCopyUiState(upToDate, deletion = DriveCopyDeletion(12, failure = failure)) }

        for (shown: DriveCopyUiState in pages.map { page: DriveCopyPage -> DriveCopyUiState(page) } + questions) {
            for (isPageDark: Boolean in listOf(true, false)) {
                state = shown
                isDark = isPageDark
                composeRule.waitForIdle()
                composeRule.assertEveryTextIsWhole("$shown, dark: $isPageDark")
            }
        }
    }

    @Test
    fun `a page with copies on asks for each thing by its button`() {
        state = DriveCopyUiState(upToDate)
        render()

        for (label: String in listOf(COPY_NOW, "Dejar de guardar", "Borrar mis copias")) {
            composeRule.onNodeWithText(label).performScrollTo().performClick()
        }

        assertEquals(
            listOf(DriveCopyIntent.CopyNowClicked, DriveCopyIntent.TurnOffClicked, DriveCopyIntent.DeleteClicked),
            sent,
        )
    }

    @Test
    fun `a change that waits says when it is kept`() {
        state = DriveCopyUiState(upToDate.copy(isUpToDate = false))
        render()

        composeRule.onNodeWithText(WHEN_COPIES_GO_UP).assertExists()
    }

    @Test
    fun `only a change that waits with no failure says when it is kept`() {
        render()
        val failed: List<DriveCopyPage> = DriveCopyFailure.entries
            .map { failure: DriveCopyFailure -> upToDate.copy(isUpToDate = false, failure = failure) }
        val others: List<DriveCopyPage> =
            listOf(upToDate, DriveCopyPage.Copying(LAST_COPY), DriveCopyPage.NothingToKeep(lastCopy = null))

        for (page: DriveCopyPage in failed + others) {
            state = DriveCopyUiState(page)

            composeRule.onNodeWithText(WHEN_COPIES_GO_UP).assertDoesNotExist()
        }
    }

    @Test
    fun `without access the button connects again in place of saving`() {
        state = DriveCopyUiState(upToDate.copy(failure = DriveCopyFailure.AccessLost))
        render()

        composeRule.onNodeWithText(CONNECT).performScrollTo().performClick()

        assertEquals(listOf<DriveCopyIntent>(DriveCopyIntent.ConnectClicked), sent)
        composeRule.onNodeWithText(COPY_NOW).assertDoesNotExist()
    }

    @Test
    fun `with nothing to keep there is no button to save`() {
        state = DriveCopyUiState(DriveCopyPage.NothingToKeep(lastCopy = null))
        render()

        composeRule.onNodeWithText(COPY_NOW).assertDoesNotExist()
        composeRule.onNodeWithText("Todavía no hay nada que guardar").assertExists()
    }

    @Test
    fun `no second copy is asked while one goes up`() {
        state = DriveCopyUiState(DriveCopyPage.Copying(LAST_COPY))
        render()

        composeRule.onNodeWithText(COPY_NOW).assertIsNotEnabled()
        composeRule.onNodeWithText("Guardando tu copia…").assertExists()
    }

    private fun render() {
        RuntimeEnvironment.setFontScale(LARGE_FONT_SCALE)
        composeRule.setContent {
            key(isDark) {
                WithFontScale(LARGE_FONT_SCALE, isDark) {
                    DriveCopyScreen(state = state, onBack = {}, onIntent = sent::add)
                }
            }
        }
    }
}
