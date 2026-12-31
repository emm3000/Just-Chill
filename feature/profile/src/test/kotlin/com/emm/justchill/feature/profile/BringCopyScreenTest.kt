package com.emm.justchill.feature.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.domain.shared.backup.DriveCopy
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.feature.profile.drive.DriveSearch
import com.emm.justchill.feature.profile.drive.ListedDriveCopy
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.IOException
import kotlin.test.assertEquals

private const val OF_ANOTHER_PHONE: String = "De otro teléfono, o de antes de reinstalar"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = SMALL_PHONE)
class BringCopyScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var pressed: List<String> = emptyList()
    private var sent: List<BringCopyIntent> = emptyList()
    private var isFileOnItsWay: Boolean by mutableStateOf(false)
    private var state: BringCopyUiState by mutableStateOf(BringCopyUiState())
    private var isDark: Boolean by mutableStateOf(true)

    @Test
    fun `no text is cut or broken on a small phone with large letters`() {
        render()

        for (page: BringCopyUiState in everyPage()) {
            for (isPageDark: Boolean in listOf(true, false)) {
                state = page
                isDark = isPageDark
                composeRule.waitForIdle()
                composeRule.assertEveryTextIsWhole("$page, dark: $isPageDark")
            }
        }
    }

    @Test
    fun `the row of the file asks for one`() {
        render()

        composeRule.onNodeWithText("Desde un archivo").performClick()

        assertEquals(listOf("file"), pressed)
    }

    @Test
    fun `no file can be chosen while a copy comes`() {
        render()
        assertFileCanBeChosen()

        isFileOnItsWay = true
        assertNoFileCanBeChosen()

        isFileOnItsWay = false
        assertFileCanBeChosen()

        state = BringCopyUiState(isBringing = true)
        assertNoFileCanBeChosen()
    }

    @Test
    fun `where copies are not available nothing names Drive`() {
        render()

        composeRule.onAllNodesWithText("Drive", substring = true).assertCountEquals(0)
    }

    @Test
    fun `Drive is searched from its row, once at a time`() {
        state = withDrive
        render()
        composeRule.onNodeWithText("Desde Google Drive").performClick()
        assertEquals(listOf("drive"), pressed)

        state = withDrive.copy(isSearchingDrive = true)

        composeRule.onNodeWithText("Buscando tus copias…").assertExists()
        composeRule.onNodeWithText("Desde Google Drive").assertHasNoClickAction()
    }

    @Test
    fun `each copy says its hour and whose it is, and is chosen with a tap`() {
        state = found
        render()

        composeRule.onNode(hasText("30 dic, 21:40") and hasText("De este teléfono")).assertExists()
        composeRule.onNode(hasText("29 dic, 8:05") and hasText(OF_ANOTHER_PHONE)).performScrollTo().performClick()

        assertEquals(listOf<BringCopyIntent>(BringCopyIntent.DriveCopyChosen(ofAnotherPhone.copy)), sent)
    }

    @Test
    fun `the copy that comes says so in its row, and nothing else can be brought`() {
        state = found.copy(isBringing = true, driveCopyOnItsWay = ofAnotherPhone.copy)
        render()

        composeRule.onNode(hasText("29 dic, 8:05") and hasText("Trayendo tu copia…")).assertHasNoClickAction()
        composeRule.onNodeWithText("30 dic, 21:40").assertHasNoClickAction()
        composeRule.onNodeWithText("Desde Google Drive").assertHasNoClickAction()
        composeRule.onNode(hasText("Desde un archivo") and hasText("El que guardaste antes")).assertHasNoClickAction()
    }

    @Test
    fun `a Drive with no copies says it and leaves the file`() {
        state = withDrive.copy(driveSearch = DriveSearch.Done(emptyList()))
        render()

        composeRule.onNodeWithText("No hay copias en tu Google Drive").assertExists()
        assertFileCanBeChosen()
    }

    @Test
    fun `a Drive that cannot be read can be tried again`() {
        state = noNetwork
        render()

        composeRule.onNodeWithText("Reintentar").performScrollTo().performClick()

        assertEquals(listOf("drive"), pressed)
    }

    private fun assertFileCanBeChosen() {
        composeRule.onNodeWithText("Desde un archivo").assertHasClickAction()
    }

    private fun assertNoFileCanBeChosen() {
        composeRule.onNodeWithText("Trayendo tu copia…").assertExists()
        composeRule.onNodeWithText("Desde un archivo").assertHasNoClickAction()
    }

    private fun render() {
        RuntimeEnvironment.setFontScale(LARGE_FONT_SCALE)
        composeRule.setContent {
            key(isDark) {
                WithFontScale(LARGE_FONT_SCALE, isDark) {
                    BringCopyScreen(
                        state = state,
                        isFileOnItsWay = isFileOnItsWay,
                        onBack = { pressed += "back" },
                        onFromDriveClick = { pressed += "drive" },
                        onFromFileClick = { pressed += "file" },
                        onUpdateAppClick = {},
                        onIntent = { intent: BringCopyIntent -> sent += intent },
                    )
                }
            }
        }
    }

    private fun everyPage(): List<BringCopyUiState> = listOf(
        BringCopyUiState(),
        BringCopyUiState(isBringing = true),
        withDrive,
        withDrive.copy(isSearchingDrive = true),
        withDrive.copy(driveSearch = DriveSearch.Done(emptyList())),
        noNetwork,
        noNetwork.copy(isSearchingDrive = true),
        found,
        found.copy(isBringing = true, driveCopyOnItsWay = ofAnotherPhone.copy),
    )

    private companion object {
        val ofThisPhone = ListedDriveCopy(DriveCopy("1", "a"), "30 dic, 21:40", isFromThisPhone = true)
        val ofAnotherPhone = ListedDriveCopy(DriveCopy("2", "b"), "29 dic, 8:05", isFromThisPhone = false)
        val withDrive = BringCopyUiState(isDriveOffered = true)
        val found: BringCopyUiState =
            withDrive.copy(driveSearch = DriveSearch.Done(listOf(ofThisPhone, ofAnotherPhone)))
        val noNetwork: BringCopyUiState =
            withDrive.copy(driveSearch = DriveSearch.Failed(DomainException.NoNetwork(IOException())))
    }
}
