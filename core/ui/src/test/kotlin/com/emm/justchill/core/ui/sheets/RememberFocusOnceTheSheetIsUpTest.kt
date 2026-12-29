package com.emm.justchill.core.ui.sheets

import android.app.Dialog
import android.view.ViewTreeObserver
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.pressBackOnTheSheet
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowDialog
import org.robolectric.util.ReflectionHelpers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val FIELD: String = "field"
private const val HALFWAY_MILLIS: Long = 100
private const val LONGER_THAN_THE_WAY_UP_MILLIS: Long = 3_000

@RunWith(RobolectricTestRunner::class)
class RememberFocusOnceTheSheetIsUpTest {

    private val animations: PhoneAnimations = PhoneAnimations()

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule(ComposeUiTestConfig(effectContext = animations))

    private lateinit var focusManager: FocusManager
    private var dismissed: Int = 0

    @Test
    fun `the field has no focus while the sheet comes up`() {
        openHalfway()

        field().assertIsNotFocused()
    }

    @Test
    fun `the field takes the focus once the sheet has arrived`() {
        openHalfway()
        val halfway: Dp = topOfTheField()

        composeRule.mainClock.advanceTimeBy(LONGER_THAN_THE_WAY_UP_MILLIS)

        assertTrue(topOfTheField() < halfway, "the sheet was already up at $halfway")
        field().assertIsFocused()
    }

    @Test
    fun `the field does not move once it has the focus`() {
        openHalfway()
        advanceUntilTheFieldHasTheFocus()
        val arrived: Dp = topOfTheField()

        composeRule.mainClock.advanceTimeBy(LONGER_THAN_THE_WAY_UP_MILLIS)

        assertEquals(arrived, topOfTheField())
    }

    @Test
    fun `the field waits for the window of a sheet that is up`() {
        composeRule.setContent { Sheet() }
        composeRule.waitForIdle()
        field().assertIsNotFocused()

        tellTheWindowItsFocus(hasFocus = true)
        composeRule.waitForIdle()

        field().assertIsFocused()
    }

    @Test
    fun `a sheet closed on its way up never gives the focus`() {
        openHalfway()

        composeRule.runOnUiThread { pressBackOnTheSheet() }

        repeat(times = 180) {
            composeRule.mainClock.advanceTimeByFrame()
            field().assertIsNotFocused()
        }
        assertEquals(1, dismissed)
    }

    @Test
    fun `the field takes the focus with the animations of the phone turned off`() {
        animations.scaleFactor = 0f

        openHalfway()

        field().assertIsFocused()
    }

    @Test
    fun `the field takes the focus again after a recreation`() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent { Sheet() }
        composeRule.waitForIdle()

        restoration.emulateSavedInstanceStateRestore()
        field().assertIsNotFocused()
        tellTheWindowItsFocus(hasFocus = true)
        composeRule.waitForIdle()

        field().assertIsFocused()
    }

    @Test
    fun `a field that lost the focus does not get it back with the window`() {
        composeRule.setContent { Sheet() }
        composeRule.waitForIdle()
        tellTheWindowItsFocus(hasFocus = true)
        composeRule.waitForIdle()
        composeRule.runOnUiThread { focusManager.clearFocus() }

        tellTheWindowItsFocus(hasFocus = false)
        composeRule.waitForIdle()
        tellTheWindowItsFocus(hasFocus = true)
        composeRule.waitForIdle()

        field().assertIsNotFocused()
    }

    private fun openHalfway() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { Sheet() }
        composeRule.mainClock.advanceTimeByFrame()
        tellTheWindowItsFocus(hasFocus = true)
        composeRule.mainClock.advanceTimeBy(HALFWAY_MILLIS)
    }

    private fun advanceUntilTheFieldHasTheFocus() {
        composeRule.mainClock.advanceTimeUntil(timeoutMillis = LONGER_THAN_THE_WAY_UP_MILLIS) {
            runCatching { field().assertIsFocused() }.isSuccess
        }
    }

    private fun tellTheWindowItsFocus(hasFocus: Boolean) {
        val observer: ViewTreeObserver = checkNotNull(latestDialog().window).decorView.viewTreeObserver
        composeRule.runOnUiThread {
            ReflectionHelpers.callInstanceMethod<Unit>(
                observer,
                "dispatchOnWindowFocusChange",
                ReflectionHelpers.ClassParameter.from(Boolean::class.javaPrimitiveType, hasFocus),
            )
        }
    }

    private fun latestDialog(): Dialog = checkNotNull(ShadowDialog.getLatestDialog())

    private fun topOfTheField(): Dp = field().getUnclippedBoundsInRoot().top

    private fun field(): SemanticsNodeInteraction = composeRule.onNodeWithTag(FIELD)

    @Composable
    private fun Sheet() {
        EmmTheme {
            EmmSheet(onDismissRequest = { dismissed++ }) {
                focusManager = LocalFocusManager.current
                Box(
                    modifier = Modifier
                        .testTag(FIELD)
                        .focusRequester(rememberFocusOnceTheSheetIsUp())
                        .fillMaxWidth()
                        .height(200.dp)
                        .focusable(),
                )
            }
        }
    }
}

private class PhoneAnimations : MotionDurationScale {
    override var scaleFactor: Float = 1f
}
