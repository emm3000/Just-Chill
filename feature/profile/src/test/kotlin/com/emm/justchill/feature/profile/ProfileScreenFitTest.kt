package com.emm.justchill.feature.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.theme.ThemeChoice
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

    private val filled: ProfileUiState = ProfileUiState(
        monthlyLimit = MonthlyLimitUi.Answered(Money(999_999_900L)),
        categoryCount = 15,
        accountNames = listOf("Yape", "Efectivo", "BCP"),
        lastExport = LastExportUi.DaysAgo(12),
        driveCopyLine = "La última, 30 dic 2025, 21:40",
    )

    private val pages: List<ProfileUiState> = listOf(
        filled,
        filled.copy(monthlyLimit = MonthlyLimitUi.Answered(amount = null)),
        ProfileUiState(
            monthlyLimit = MonthlyLimitUi.Unreadable,
            hasCategoryReadFailed = true,
            hasAccountReadFailed = true,
        ),
        filled.copy(theme = ThemeChoice.Phone),
        filled.copy(isExporting = true),
        filled.copy(driveCopyLine = "Todavía sin copia"),
    )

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
    fun `no text of the sheets is cut or broken on a small phone with large letters`() {
        val sheets: List<ProfileUiState> =
            ThemeChoice.entries.map { theme: ThemeChoice ->
                filled.copy(theme = theme, dialog = ProfileDialog.Theme)
            }

        assertEveryStateIsWhole(sheets)
    }

    @Test
    fun `no text of the files to save is cut or broken on a small phone with large letters`() {
        val exports: List<ProfileUiState> = listOf(null, CsvExportFailureUi(isShown = true))
            .map { failure: CsvExportFailureUi? -> filled.copy(dialog = ProfileDialog.Export, csvFailure = failure) }

        assertEveryStateIsWhole(exports)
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
}
