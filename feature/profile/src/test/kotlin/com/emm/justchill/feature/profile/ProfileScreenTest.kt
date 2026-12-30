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
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.profile.cloud.CloudCopyStatus
import com.emm.justchill.feature.profile.cloud.momentOn
import com.emm.justchill.feature.profile.identity.SessionUiState
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

private val CLOUD_WORDS: List<String> = listOf("nube", "tu cuenta", "qa@example.com", "permiso")

@RunWith(RobolectricTestRunner::class)
class ProfileScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val upToDate: CloudCopyStatus = CloudCopyStatus.UpToDate(momentOn(day = 27), hasSomethingToCopy = true)
    private var pressed: List<String> = emptyList()

    @Test
    fun `every row opens its own thing`() {
        render(signedInProfile.copy(cloudCopy = upToDate, isCloudBackupAvailable = true))
        val rows: List<String> = listOf(
            "Límite del mes",
            "Categorías",
            "Con qué pagas",
            "Copia en la nube",
            "Guardar en un archivo",
            "Traer una copia",
            "Tema",
            "Privacidad",
            "qa@example.com",
        )

        for (row: String in rows) press(row)

        assertEquals(
            listOf(
                "limit",
                "categories",
                "accounts",
                "cloud copy",
                "export",
                "import",
                "theme",
                "privacy",
                "identity",
            ),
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
    fun `signed out, the row of the cloud copy opens its page`() {
        render(ProfileUiState(session = SessionUiState.SignedOut, isCloudBackupAvailable = true))

        press("Copia en la nube")

        assertEquals(listOf("cloud copy"), pressed)
    }

    @Test
    fun `a healthy copy raises no notice`() {
        render(withCloudBackup(upToDate))

        composeRule.onNodeWithText("Tu copia está al día").assertDoesNotExist()
        composeRule.onNodeWithText("La última, hoy").assertExists()
    }

    @Test
    fun `where the cloud copy is on the page speaks of it`() {
        render(withCloudBackup(CloudCopyStatus.ConsentPending))

        for (word: String in CLOUD_WORDS) composeRule.onAllNodes(speaksOf(word)).onFirst().assertExists()
    }

    @Test
    fun `where the cloud copy is off and nobody is signed in nothing speaks of an account`() {
        render(ProfileUiState(session = SessionUiState.SignedOut, cloudCopy = CloudCopyStatus.ConsentPending))

        for (word: String in CLOUD_WORDS + "sesión") composeRule.onAllNodes(speaksOf(word)).assertCountEquals(0)
    }

    @Test
    fun `where the cloud copy is off the row of the account says no word of a copy`() {
        render(signedInProfile.copy(cloudCopy = CloudCopyStatus.ConsentPending))

        composeRule.onNodeWithText("La app ya no la necesita").assertExists()
        for (word: String in listOf("nube", "permiso", "tu copia")) {
            composeRule.onAllNodes(speaksOf(word)).assertCountEquals(0)
        }
    }

    @Test
    fun `where the cloud copy is off the row of the account opens its page`() {
        render(signedInProfile)

        press("qa@example.com")

        assertEquals(listOf("identity"), pressed)
    }

    @Test
    fun `where the cloud copy is on the account is there for the copy`() {
        render(withCloudBackup(upToDate))

        composeRule.onNodeWithText("Solo sirve para tu copia").assertExists()
    }

    @Test
    fun `where the cloud copy is off both ways of a file are there`() {
        render(signedInProfile)

        press("Guardar en un archivo")
        press("Traer una copia")

        assertEquals(listOf("export", "import"), pressed)
    }

    @Test
    fun `no copy is brought while a file is being saved`() {
        var state: ProfileUiState by mutableStateOf(ProfileUiState())
        composeRule.setContent { EmmTheme { ProfileScreen(state = state) } }
        composeRule.onNode(hasText("Traer una copia") and hasClickAction()).assertExists()
        val saving: List<ProfileUiState> =
            listOf(ProfileUiState(op = ProfileOp.Exporting), ProfileUiState(isChoosingFile = true))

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
                    onCloudCopyClick = { pressed += "cloud copy" },
                    onExportClick = { pressed += "export" },
                    onBringCopyClick = { pressed += "import" },
                    onThemeClick = { pressed += "theme" },
                    onPrivacyClick = { pressed += "privacy" },
                    onIdentityClick = { pressed += "identity" },
                )
            }
        }
    }

    private fun withCloudBackup(status: CloudCopyStatus): ProfileUiState =
        signedInProfile.copy(cloudCopy = status, isCloudBackupAvailable = true)
}
