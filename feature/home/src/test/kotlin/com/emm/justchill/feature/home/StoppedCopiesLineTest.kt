package com.emm.justchill.feature.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.shared.backup.StoppedCopies
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi", fontScale = 2f)
class StoppedCopiesLineTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val textOfEach: Map<StoppedCopies, String> = mapOf(
        StoppedCopies.AccessLost to "Google ya no nos da permiso para guardar copias. Conéctalo otra vez",
        StoppedCopies.DriveFull to "Tu cuenta de Google está llena. Libera espacio para tus copias",
        StoppedCopies.ChangesWaiting to "Tus cambios llevan más de un día sin copia. Guárdalos ahora",
    )
    private var state: HomeUiState by mutableStateOf(stateOf(comparedPage()))
    private var driveCopyOpenings: Int = 0

    @Test
    fun `each reason is read whole at the largest size, on every page of Inicio`() {
        render()
        val pages: List<HomeUiState> = listOf(
            stateOf(comparedPage()),
            stateOf(comparedPage(), hasFailedRead = true),
            stateOf(pageOn(december(27))),
            stateOf(HomePage.EmptyLedger(december(27))),
            HomeUiState(today = december(27)),
            HomeUiState(today = december(27), hasFailedRead = true),
        )

        pages.forEach { page: HomeUiState ->
            textOfEach.forEach { [reason: StoppedCopies, text: String] ->
                state = page.copy(stoppedCopies = reason)

                composeRule.onNodeWithText(text).assertIsDisplayed()
                assertFalse(composeRule.onNodeWithText(text, useUnmergedTree = true).isTextCut(), text)
            }
        }
    }

    @Test
    fun `the line is one button that opens the page of the copies`() {
        state = state.copy(stoppedCopies = StoppedCopies.DriveFull)
        render()

        composeRule.onNodeWithText(textOfEach.getValue(StoppedCopies.DriveFull))
            .assert(hasClickAction())
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(1, driveCopyOpenings)
    }

    private fun render() {
        composeRule.setContent {
            EmmTheme {
                HomeScreen(
                    state = state,
                    onIntent = {},
                    onOpenSearch = {},
                    onOpenSettings = {},
                    onOpenTransaction = {},
                    onOpenLimitPad = {},
                    onBringCopy = {},
                    onOpenDriveCopy = { driveCopyOpenings++ },
                )
            }
        }
    }
}
