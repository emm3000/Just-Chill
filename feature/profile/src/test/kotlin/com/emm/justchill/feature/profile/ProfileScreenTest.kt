package com.emm.justchill.feature.profile

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.ui.theme.EmmTheme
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

    private var pressed: List<String> = emptyList()

    @Test
    fun `every row opens its own thing`() {
        render(signedInProfile.copy(backupRow = BackupRowUi.UpToDate(0), isCloudBackupAvailable = true))
        val rows: List<String> = listOf(
            "Categorías",
            "Con qué pagas",
            "Deudas",
            "Copia en la nube",
            "Guardar en un archivo",
            "Traer una copia",
            "Tema",
            "Privacidad",
            "qa@example.com",
        )

        for (row: String in rows) press(row)

        assertEquals(
            listOf("categories", "accounts", "loans", "backup", "export", "import", "theme", "privacy", "identity"),
            pressed,
        )
    }

    @Test
    fun `signed out, the row of the cloud copy opens the sign-in`() {
        render(ProfileUiState(session = SessionUiState.SignedOut, isCloudBackupAvailable = true))

        press("Copia en la nube")

        assertEquals(listOf("sign-in"), pressed)
    }

    @Test
    fun `the notice of a pending permission opens the sheet that asks for it`() {
        render(withCloudBackup(BackupRowUi.DisclosurePending))

        press("Revisar")

        assertEquals(listOf("backup"), pressed)
    }

    @Test
    fun `the notice of an old copy makes another`() {
        render(withCloudBackup(BackupRowUi.Stale(12)))

        press("Hacer una copia")

        assertEquals(listOf("back up"), pressed)
    }

    @Test
    fun `the notice of a failed copy tries again`() {
        render(withCloudBackup(BackupRowUi.Failed(BackupFailureReason.Network, LastSnapshot.None)))

        press("Reintentar")

        assertEquals(listOf("back up"), pressed)
    }

    @Test
    fun `the notice of an expired session opens the account that has to close it`() {
        render(withCloudBackup(BackupRowUi.Failed(BackupFailureReason.Unauthorized, LastSnapshot.None)))

        press("Ver tu cuenta")

        assertEquals(listOf("identity"), pressed)
    }

    @Test
    fun `a healthy copy raises no notice`() {
        render(withCloudBackup(BackupRowUi.UpToDate(0)))

        composeRule.onNodeWithText("Tu última copia es de hoy").assertDoesNotExist()
        composeRule.onNodeWithText("La última, hoy").assertExists()
    }

    @Test
    fun `where the cloud copy is on the page speaks of it`() {
        render(withCloudBackup(BackupRowUi.DisclosurePending))

        for (word: String in CLOUD_WORDS) composeRule.onAllNodes(speaksOf(word)).onFirst().assertExists()
    }

    @Test
    fun `where the cloud copy is off nothing speaks of it, even signed in`() {
        render(signedInProfile.copy(backupRow = BackupRowUi.DisclosurePending))

        for (word: String in CLOUD_WORDS + "sesión") composeRule.onAllNodes(speaksOf(word)).assertCountEquals(0)
    }

    @Test
    fun `where the cloud copy is off both ways of a file are there`() {
        render(signedInProfile)

        press("Guardar en un archivo")
        press("Traer una copia")

        assertEquals(listOf("export", "import"), pressed)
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
                    onCategoriesClick = { pressed += "categories" },
                    onAccountsClick = { pressed += "accounts" },
                    onLoansClick = { pressed += "loans" },
                    onBackupClick = { pressed += "backup" },
                    onBackUpNowClick = { pressed += "back up" },
                    onSignInClick = { pressed += "sign-in" },
                    onExportClick = { pressed += "export" },
                    onImportClick = { pressed += "import" },
                    onThemeClick = { pressed += "theme" },
                    onPrivacyClick = { pressed += "privacy" },
                    onIdentityClick = { pressed += "identity" },
                )
            }
        }
    }

    private fun withCloudBackup(row: BackupRowUi): ProfileUiState =
        signedInProfile.copy(backupRow = row, isCloudBackupAvailable = true)
}
