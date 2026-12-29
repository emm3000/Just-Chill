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
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.backup.preview.LedgerFigures
import com.emm.justchill.core.domain.shared.backup.preview.LeftAlone
import com.emm.justchill.core.presentation.theme.ThemeChoice
import com.emm.justchill.feature.profile.cloud.CloudCopyStatus
import com.emm.justchill.feature.profile.cloud.everyCloudCopyStatus
import com.emm.justchill.feature.profile.cloud.momentOn
import com.emm.justchill.feature.profile.identity.SessionUiState
import com.emm.justchill.feature.profile.replace.ReplaceFailure
import com.emm.justchill.feature.profile.replace.ReplaceQuestion
import com.emm.justchill.feature.profile.replace.ReplaceStep
import com.emm.justchill.feature.profile.replace.fullLoss
import com.emm.justchill.feature.profile.replace.questionOf
import com.emm.justchill.feature.profile.replace.toText
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test

private const val USUAL_FONT_SCALE: Float = 1f
private const val LARGEST_FONT_SCALE: Float = 2f

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = SMALL_PHONE)
class ProfileScreenFitTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val filled: ProfileUiState = signedInProfile.copy(
        monthlyLimit = MonthlyLimitUi.Answered(Money(999_999_900L)),
        categoryCount = 15,
        accountNames = listOf("Yape", "Efectivo", "BCP"),
        lastExport = LastExportUi.DaysAgo(12),
    )
    private val withCloudBackup: ProfileUiState = filled.copy(isCloudBackupAvailable = true)
    private val asksConsent: ProfileUiState = withCloudBackup.copy(
        cloudCopy = CloudCopyStatus.ConsentPending,
        dialog = ProfileDialog.CloudConsent,
    )
    private val upToDate: CloudCopyStatus = CloudCopyStatus.UpToDate(momentOn(day = 27), hasSomethingToCopy = true)

    private val pages: List<ProfileUiState> = listOf(
        filled,
        filled.copy(monthlyLimit = MonthlyLimitUi.Answered(amount = null)),
        ProfileUiState(
            session = SessionUiState.SignedOut,
            monthlyLimit = MonthlyLimitUi.Unreadable,
            hasCategoryReadFailed = true,
            hasAccountReadFailed = true,
        ),
        withCloudBackup.copy(session = SessionUiState.SignedOut),
        withCloudBackup.copy(session = SessionUiState.Initializing),
        filled.copy(theme = ThemeChoice.Phone),
    ) + everyCloudCopyStatus.map { status: CloudCopyStatus -> withCloudBackup.copy(cloudCopy = status) } +
        ProfileOp.entries.map { op: ProfileOp -> withCloudBackup.copy(op = op, cloudCopy = upToDate) }

    private var drawn: Pair<ProfileUiState, Boolean> by mutableStateOf(filled to true)

    @Test
    fun `no text of the page is cut or broken on a small phone with large letters`() {
        assertEveryStateIsWhole(pages)
    }

    @Test
    fun `no text of the page is cut or broken with letters of the usual size`() {
        assertEveryStateIsWhole(pages, USUAL_FONT_SCALE)
    }

    @Test
    fun `no text of the page is cut or broken with the largest letters`() {
        assertEveryStateIsWhole(pages, LARGEST_FONT_SCALE)
    }

    @Test
    fun `no text of the question before replacing is cut or broken with letters of the usual size`() {
        assertEveryStateIsWhole(everyQuestionOnThePage(), USUAL_FONT_SCALE)
    }

    @Test
    fun `no text of the question before replacing is cut or broken with the largest letters`() {
        assertEveryStateIsWhole(everyQuestionOnThePage(), LARGEST_FONT_SCALE)
    }

    @Test
    fun `no text of the sheets is cut or broken on a small phone with large letters`() {
        val sheets: List<ProfileUiState> =
            ThemeChoice.entries.map { theme: ThemeChoice ->
                filled.copy(theme = theme, dialog = ProfileDialog.Theme)
            } + asksConsent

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
        drawn = asksConsent to true

        composeRule.onNodeWithText("Entendido, hacer la copia").assertIsDisplayed()
        composeRule.onNodeWithText("Ahora no").assertIsDisplayed()
    }

    private fun assertEveryStateIsWhole(states: List<ProfileUiState>, fontScale: Float = LARGE_FONT_SCALE) {
        render(fontScale)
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
            val [state: ProfileUiState, isDark: Boolean] = drawn
            key(drawn) {
                WithFontScale(fontScale, isDark) { ProfileScreen(state = state, appVersion = "2.7.0") }
            }
        }
    }

    private fun everyQuestionOnThePage(): List<ProfileUiState> = everyQuestion().map { question: ReplaceQuestion ->
        filled.copy(dialog = ProfileDialog.Replace(question))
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
}
