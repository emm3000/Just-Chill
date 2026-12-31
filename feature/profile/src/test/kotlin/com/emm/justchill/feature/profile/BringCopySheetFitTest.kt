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
import com.emm.justchill.core.domain.shared.backup.CopySource
import com.emm.justchill.core.domain.shared.backup.preview.LedgerFigures
import com.emm.justchill.core.domain.shared.backup.preview.LeftAlone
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
class BringCopySheetFitTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var drawn: Pair<BringCopySheet, Boolean> by mutableStateOf(BringCopySheet.None to true)

    @Test
    fun `no text of the question before replacing is cut or broken with letters of the usual size`() {
        assertEverySheetIsWhole(everyQuestion().map(BringCopySheet::Replace), USUAL_FONT_SCALE)
    }

    @Test
    fun `no text of the question before replacing is cut or broken with the largest letters`() {
        assertEverySheetIsWhole(everyQuestion().map(BringCopySheet::Replace), LARGEST_FONT_SCALE)
    }

    @Test
    fun `no text of the sheets is cut or broken on a small phone with large letters`() {
        val sheets: List<BringCopySheet> =
            CopySource.entries.flatMap { source: CopySource ->
                RefusedFile.entries.map { reason: RefusedFile -> BringCopySheet.FileRefused(reason, source) }
            } + everyQuestion().map(BringCopySheet::Replace)

        assertEverySheetIsWhole(sheets, LARGE_FONT_SCALE)
    }

    @Test
    fun `replacing can be answered without scrolling on a small phone with large letters`() {
        render(LARGE_FONT_SCALE)
        for (question: ReplaceQuestion in everyQuestion()) {
            drawn = BringCopySheet.Replace(question) to true
            composeRule.waitForIdle()

            composeRule.onNodeWithText("Cancelar").assertIsDisplayed()
            question.failure?.let { failure: ReplaceFailure ->
                composeRule.onNodeWithContentDescription(failure.toText()).assertIsDisplayed()
            }
        }
    }

    private fun assertEverySheetIsWhole(sheets: List<BringCopySheet>, fontScale: Float) {
        render(fontScale)
        for (sheet: BringCopySheet in sheets) {
            for (isDark: Boolean in listOf(true, false)) {
                drawn = sheet to isDark
                composeRule.waitForIdle()

                composeRule.assertEveryTextIsWhole("$sheet, dark: $isDark")
            }
        }
    }

    private fun render(fontScale: Float) {
        RuntimeEnvironment.setFontScale(fontScale)
        composeRule.setContent {
            val [sheet: BringCopySheet, isDark: Boolean] = drawn
            key(drawn) {
                WithFontScale(fontScale, isDark) {
                    BringCopyScreen(
                        state = BringCopyUiState(sheet = sheet),
                        isFileOnItsWay = false,
                        onBack = {},
                        onFromDriveClick = {},
                        onFromFileClick = {},
                        onUpdateAppClick = {},
                        onIntent = {},
                    )
                }
            }
        }
    }

    private fun everyQuestion(): List<ReplaceQuestion> {
        val fullest: ReplaceQuestion = questionOf(
            onlyOnPhone = fullLoss,
            leftAlone = LeftAlone(lentDebts = 0, borrowedDebts = 12, monthsThatSetLimit = 3),
            phone = LedgerFigures(movements = 123_456, debts = 1_234),
            copy = LedgerFigures(movements = 99_999, debts = 1),
            unreadRowsOfCopy = 12_345,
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
