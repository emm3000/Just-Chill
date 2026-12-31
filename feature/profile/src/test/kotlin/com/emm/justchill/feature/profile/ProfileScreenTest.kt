package com.emm.justchill.feature.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class ProfileScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var pressed: List<String> = emptyList()

    @Test
    fun `every row opens its own thing`() {
        render(ProfileUiState(driveCopyLine = "Apagada"))
        val rows: List<String> = listOf(
            "Límite del mes",
            "Categorías",
            "Con qué pagas",
            "Copia en Google Drive",
            "Guardar en un archivo",
            "Traer una copia",
            "Tema",
            "Privacidad",
        )

        for (row: String in rows) press(row)

        assertEquals(
            listOf("limit", "categories", "accounts", "drive", "export", "import", "theme", "privacy"),
            pressed,
        )
    }

    @Test
    fun `the arrow leaves the page`() {
        render(ProfileUiState())

        composeRule.onNodeWithContentDescription("Volver").performClick()

        assertEquals(listOf("back"), pressed)
    }

    @Test
    fun `nothing speaks of an account or of the cloud`() {
        render(ProfileUiState())

        for (word: String in listOf("nube", "tu cuenta", "permiso", "sesión")) {
            composeRule.onAllNodes(speaksOf(word)).assertCountEquals(0)
        }
    }

    @Test
    fun `where Drive keeps copies the row that brings one names both places`() {
        render(ProfileUiState(driveCopyLine = "Apagada"))

        composeRule.onNodeWithText("Desde Google Drive o un archivo").assertExists()
        assertEquals("Buscar una copia en Google Drive o en un archivo", actionOfBringingACopy())
    }

    @Test
    fun `where Drive keeps no copies the row that brings one names only the file`() {
        render(ProfileUiState(driveCopyLine = null))

        composeRule.onNodeWithText("Desde un archivo que guardaste").assertExists()
        assertEquals("Buscar una copia en un archivo", actionOfBringingACopy())
        composeRule.onAllNodes(speaksOf("Drive")).assertCountEquals(0)
    }

    @Test
    fun `no copy is brought while a file is being saved`() {
        var state: ProfileUiState by mutableStateOf(ProfileUiState())
        composeRule.setContent { EmmTheme { ProfileScreen(state = state) } }
        composeRule.onNode(hasText("Traer una copia") and hasClickAction()).assertExists()
        val saving: List<ProfileUiState> =
            listOf(ProfileUiState(isExporting = true), ProfileUiState(isChoosingFile = true))

        for (shown: ProfileUiState in saving) {
            state = shown

            composeRule.onNodeWithText("Traer una copia").assertExists()
            composeRule.onNode(hasText("Traer una copia") and hasClickAction()).assertDoesNotExist()
        }
    }

    @Test
    fun `the version closes the page`() {
        render(ProfileUiState())

        composeRule.onNodeWithText("Versión 2.7.0").performScrollTo().assertIsDisplayed()
    }

    private fun press(label: String) {
        composeRule.onNode(hasText(label) and hasClickAction()).performScrollTo().performClick()
    }

    private fun actionOfBringingACopy(): String? =
        composeRule.onNodeWithText("Traer una copia").fetchSemanticsNode().config[SemanticsActions.OnClick].label

    private fun speaksOf(word: String): SemanticsMatcher = hasText(word, substring = true, ignoreCase = true) or
        SemanticsMatcher("its action speaks of $word") { node ->
            val label: String? =
                if (SemanticsActions.OnClick in node.config) node.config[SemanticsActions.OnClick].label else null
            label.orEmpty().contains(word, ignoreCase = true)
        }

    private fun render(state: ProfileUiState) {
        composeRule.setContent {
            EmmTheme {
                ProfileScreen(
                    state = state,
                    appVersion = "2.7.0",
                    onLimitClick = { pressed += "limit" },
                    onCategoriesClick = { pressed += "categories" },
                    onAccountsClick = { pressed += "accounts" },
                    onBack = { pressed += "back" },
                    onExportClick = { pressed += "export" },
                    onDriveCopyClick = { pressed += "drive" },
                    onBringCopyClick = { pressed += "import" },
                    onThemeClick = { pressed += "theme" },
                    onPrivacyClick = { pressed += "privacy" },
                )
            }
        }
    }
}
