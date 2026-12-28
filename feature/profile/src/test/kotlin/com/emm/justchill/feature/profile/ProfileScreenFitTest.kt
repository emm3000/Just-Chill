package com.emm.justchill.feature.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.emm.justchill.core.domain.shared.backup.BackupFailureReason
import com.emm.justchill.core.domain.shared.backup.preview.LedgerFigures
import com.emm.justchill.core.domain.shared.backup.preview.LeftAlone
import com.emm.justchill.core.presentation.theme.ThemeChoice
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = SMALL_PHONE)
class ProfileScreenFitTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val filled: ProfileUiState = signedInProfile.copy(
        categoryCount = 15,
        accountNames = listOf("Yape", "Efectivo", "BCP"),
        lastExport = LastExportUi.DaysAgo(12),
    )
    private val withCloudBackup: ProfileUiState = filled.copy(isCloudBackupAvailable = true)

    private val pages: List<ProfileUiState> = listOf(
        filled,
        ProfileUiState(session = SessionUiState.SignedOut, hasCategoryReadFailed = true, hasAccountReadFailed = true),
        withCloudBackup.copy(session = SessionUiState.SignedOut),
        withCloudBackup.copy(session = SessionUiState.Initializing),
        filled.copy(theme = ThemeChoice.Phone),
    ) + everyBackupRow().map { row: BackupRowUi -> withCloudBackup.copy(backupRow = row) } +
        ProfileOp.entries.map { op: ProfileOp -> withCloudBackup.copy(op = op, backupRow = BackupRowUi.UpToDate(0)) }

    private var drawn: Pair<ProfileUiState, Boolean> by mutableStateOf(filled to true)

    @Test
    fun `no text of the page is cut or broken on a small phone with large letters`() {
        assertEveryStateIsWhole(pages)
    }

    @Test
    fun `no text of the sheets is cut or broken on a small phone with large letters`() {
        val sheets: List<ProfileUiState> =
            everyBackupRow().map { row: BackupRowUi ->
                withCloudBackup.copy(backupRow = row, dialog = ProfileDialog.Backup)
            } + withCloudBackup.copy(dialog = ProfileDialog.Identity) +
                ThemeChoice.entries.map { theme: ThemeChoice ->
                    filled.copy(theme = theme, dialog = ProfileDialog.Theme)
                }

        assertEveryStateIsWhole(sheets)
    }

    @Test
    fun `no text of the files is cut or broken on a small phone with large letters`() {
        val dialogs: List<ProfileDialog> = RefusedFile.entries.map(ProfileDialog::FileRefused) +
            everyQuestion().map(ProfileDialog::Replace)
        val exports: List<ProfileUiState> = listOf(null, CsvExportFailureUi(isShown = true))
            .map { failure: CsvExportFailureUi? -> filled.copy(dialog = ProfileDialog.Export, csvFailure = failure) }

        assertEveryStateIsWhole(exports + dialogs.map { dialog: ProfileDialog -> filled.copy(dialog = dialog) })
    }

    @Test
    fun `replacing can be answered without scrolling on a small phone with large letters`() {
        render(LARGE_FONT_SCALE)
        for (question: ReplaceQuestion in everyQuestion()) {
            drawn = filled.copy(dialog = ProfileDialog.Replace(question)) to true
            composeRule.waitForIdle()

            composeRule.onNodeWithText("Cancelar").assertIsDisplayed()
            question.failure?.let { failure: ReplaceFailure ->
                composeRule.onNodeWithContentDescription(failure.toText()).assertIsDisplayed()
            }
        }
    }

    @Test
    fun `the permission can be given without scrolling on a small phone with large letters`() {
        render(LARGE_FONT_SCALE)
        drawn = withCloudBackup.copy(
            backupRow = BackupRowUi.DisclosurePending,
            dialog = ProfileDialog.Backup,
        ) to true

        composeRule.onNodeWithText(BACKUP_DESTINATION_DISCLOSURE_ACTION).assertIsDisplayed()
        composeRule.onNodeWithText("Verificar respaldo").assertIsDisplayed()
    }

    private fun assertEveryStateIsWhole(states: List<ProfileUiState>) {
        render(LARGE_FONT_SCALE)
        for (state: ProfileUiState in states) {
            for (isDark: Boolean in listOf(true, false)) {
                drawn = state to isDark
                composeRule.waitForIdle()

                composeRule.assertEveryTextIsWhole("$state, dark: $isDark")
            }
        }
    }

    private fun render(fontScale: Float) {
        RuntimeEnvironment.setFontScale(fontScale)
        composeRule.setContent {
            val (state: ProfileUiState, isDark: Boolean) = drawn
            key(drawn) {
                WithFontScale(fontScale, isDark) { ProfileScreen(state = state, appVersion = "2.7.0") }
            }
        }
    }

    private fun everyQuestion(): List<ReplaceQuestion> {
        val fullest: ReplaceQuestion = questionOf(
            onlyOnPhone = fullLoss,
            leftAlone = LeftAlone(lentDebts = 0, borrowedDebts = 12, monthsThatSetLimit = 3),
            phone = LedgerFigures(movements = 123_456, debts = 1_234),
            copy = LedgerFigures(movements = 99_999, debts = 1),
        )
        return listOf(
            questionOf(),
            fullest,
            fullest.copy(hasSavedPhoneFirst = true),
            fullest.copy(step = ReplaceStep.SavingFirst),
            fullest.copy(step = ReplaceStep.Replacing),
        ) + ReplaceFailure.entries.map(fullest::askingAgain)
    }

    private fun everyBackupRow(): List<BackupRowUi> = listOf(
        BackupRowUi.DisclosurePending,
        BackupRowUi.BackingUp,
        BackupRowUi.Never,
        BackupRowUi.Unreadable,
        BackupRowUi.Failed(BackupFailureReason.Network, LastSnapshot.None),
        BackupRowUi.Failed(BackupFailureReason.Unauthorized, LastSnapshot.AgeUnknown),
        BackupRowUi.Failed(null, LastSnapshot.DaysAgo(days = 120, isStale = true)),
        BackupRowUi.Stale(120),
        BackupRowUi.UpToDate(120),
    )
}
