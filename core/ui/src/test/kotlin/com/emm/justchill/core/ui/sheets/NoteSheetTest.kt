package com.emm.justchill.core.ui.sheets

import android.app.Dialog
import android.view.View
import android.view.ViewTreeObserver
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.AccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.emm.justchill.core.ui.colorAt
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.pressBackOnTheSheet
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import org.robolectric.util.ReflectionHelpers
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

private const val LEFT_OUT: String = "Caben 120 caracteres. Lo último no entró."
private const val EMOJI: String = "\uD83C\uDF55"
private val Keyboard: Dp = 300.dp

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class NoteSheetTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors
    private var isDark: Boolean by mutableStateOf(true)
    private var note: String by mutableStateOf("")
    private var isSaving: Boolean by mutableStateOf(false)
    private var rewriteCount: Int by mutableIntStateOf(0)
    private val closedWith: MutableList<String> = mutableListOf()

    @Test
    fun `the field takes the focus as soon as the window of the sheet has it`() {
        render()
        field().assertIsNotFocused()

        giveTheWindowTheFocus()

        field().assertIsFocused()
    }

    @Test
    fun `what is typed goes after the note it opened with`() {
        note = "Menú"
        render()

        type(" con Ana")

        assertEquals("Menú con Ana", note)
    }

    @Test
    fun `the back button keeps what was typed`() {
        render()
        type("Taxi")

        pressBack()

        assertEquals(listOf("Taxi"), closedWith)
    }

    @Test
    fun `a tap outside keeps what was typed`() {
        render()
        type("Taxi")

        composeRule.onNode(isDialog()).performTouchInput { click(Offset(x = centerX, y = 40.dp.toPx())) }
        composeRule.waitForIdle()

        assertEquals(listOf("Taxi"), closedWith)
    }

    @Test
    fun `the button closes`() {
        render()

        composeRule.onNodeWithText("Listo").performClick()

        assertEquals(listOf(""), closedWith)
    }

    @Test
    fun `the key of the keyboard that ends closes`() {
        render()

        field().performImeAction()

        assertEquals(listOf(""), closedWith)
    }

    @Test
    fun `an emptied field clears the note`() {
        note = "Taxi"
        render()

        field().performTextClearance()
        composeRule.waitForIdle()

        assertEquals("", note)
    }

    @Test
    fun `a space at the end stays in the field while the next word comes`() {
        render()

        type("Taxi ")
        type("a casa")

        assertEquals("Taxi a casa", note)
    }

    @Test
    fun `a space typed in the middle of a note stays`() {
        note = "Menúcon Ana"
        render()

        field().performTextInputSelection(TextRange(4))
        type(" ")

        assertEquals("Menú con Ana", note)
    }

    @Test
    fun `a note of 120 characters fits`() {
        render()

        type("a".repeat(120))

        assertEquals("a".repeat(120), note)
        composeRule.onNodeWithText(LEFT_OUT).assertDoesNotExist()
    }

    @Test
    fun `the character 121 is left out with a warning`() {
        note = "a".repeat(120)
        render()

        type("b")

        assertEquals("a".repeat(120), note)
        composeRule.onNodeWithText(LEFT_OUT).assertIsDisplayed()
    }

    @Test
    fun `an emoji that ends at the limit fits`() {
        note = "a".repeat(118)
        render()

        type(EMOJI)

        assertEquals("a".repeat(118) + EMOJI, note)
        composeRule.onNodeWithText(LEFT_OUT).assertDoesNotExist()
    }

    @Test
    fun `an emoji that crosses the limit is left out whole`() {
        note = "a".repeat(119)
        render()

        type(EMOJI)

        assertEquals("a".repeat(119), note)
        composeRule.onNodeWithText(LEFT_OUT).assertIsDisplayed()
    }

    @Test
    fun `the warning leaves with the next edit that fits`() {
        note = "a".repeat(120)
        render()
        type("b")
        composeRule.onNodeWithText(LEFT_OUT).assertIsDisplayed()

        replace("Taxi")

        composeRule.onNodeWithText(LEFT_OUT).assertDoesNotExist()
    }

    @Test
    fun `a saved note over the limit opens whole`() {
        val long: String = "a".repeat(200)
        note = long
        render()

        field().assertTextEquals(long)
    }

    @Test
    fun `a saved note over the limit can get shorter`() {
        note = "a".repeat(200)
        render()

        replace("a".repeat(199))

        assertEquals("a".repeat(199), note)
    }

    @Test
    fun `a saved note over the limit cannot grow`() {
        note = "a".repeat(200)
        render()

        replace("a".repeat(201))

        assertEquals("a".repeat(200), note)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `the keyboard does not cover the button under the longest note`() {
        note = "Almuerzo con Ana ".repeat(40).trim()
        render()
        type("b")
        composeRule.onNodeWithText(LEFT_OUT).assertIsDisplayed()
        val closed: Dp = bottomOf("Listo")

        openKeyboard()

        assertTrue(closed > 640.dp - Keyboard, "the button was at $closed")
        assertTrue(bottomOf("Listo") <= 640.dp - Keyboard, "the button is at ${bottomOf("Listo")}")
        assertTrue(boundsOf("Listo").height >= 56.dp)
        assertTrue(field().getUnclippedBoundsInRoot().height >= 56.dp)
        assertTrue(field().getUnclippedBoundsInRoot().bottom <= boundsOf(LEFT_OUT).top)
        assertTrue(boundsOf(LEFT_OUT).bottom <= boundsOf("Listo").top)
        assertTrue(composeRule.onNodeWithText("Nota").getUnclippedBoundsInRoot().top >= 0.dp)
        assertFalse(composeRule.onNodeWithText("Listo", useUnmergedTree = true).isTextCut())
    }

    @Test
    fun `the field grows with a note of several lines`() {
        note = "Taxi"
        render()
        val oneLine: Dp = field().getUnclippedBoundsInRoot().height

        replace("Almuerzo con Ana y con su hermana en el mercado del centro")

        assertEquals(56f, oneLine.value, absoluteTolerance = 0.5f)
        assertTrue(field().getUnclippedBoundsInRoot().height > oneLine)
    }

    @Test
    fun `the button that only closes is not lime in either theme`() {
        render()

        listOf(true, false).forEach { dark: Boolean ->
            isDark = dark
            composeRule.waitForIdle()
            assertEquals(colors.textPrimary, composeRule.onNodeWithText("Listo").colorAt(12.dp, 30.dp), "dark $dark")
        }
    }

    @Test
    fun `a swipe down keeps what was typed`() {
        render()
        type("Taxi")

        composeRule.onNodeWithText("Nota").performTouchInput { swipeDown(startY = centerY, endY = 600.dp.toPx()) }
        composeRule.waitForIdle()

        assertEquals(listOf("Taxi"), closedWith)
    }

    @Test
    fun `a letter typed in the frame that closes is handed over`() {
        val ways: Map<String, () -> () -> Boolean> = mapOf(
            "Listo" to { actionOf(composeRule.onNodeWithText("Listo"), SemanticsActions.OnClick) },
            "done key" to { actionOf(field(), SemanticsActions.OnImeAction) },
        )
        render()

        ways.forEach { [_, way: () -> () -> Boolean] ->
            replace("Tax")
            val insert: (AnnotatedString) -> Boolean =
                assertNotNull(field().fetchSemanticsNode().config[SemanticsActions.InsertTextAtCursor].action)
            val close: () -> Boolean = way()
            composeRule.runOnUiThread {
                check(insert(AnnotatedString("i")))
                check(close())
            }
            composeRule.waitForIdle()
        }

        assertEquals(listOf("Taxi", "Taxi"), closedWith)
    }

    @Test
    fun `a text pasted over the limit is left out whole`() {
        note = "Taxi"
        render()

        type("a".repeat(130))

        field().assertTextEquals("Taxi")
        composeRule.onNodeWithText(LEFT_OUT).assertIsDisplayed()
    }

    @Test
    fun `the cursor stays after a space typed in the middle of a note`() {
        note = "Menúcon Ana"
        render()
        field().performTextInputSelection(TextRange(4))

        type(" ")

        assertEquals(TextRange(5), field().fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange])
    }

    @Test
    fun `nothing is typed while it is being saved`() {
        note = "Taxi"
        isSaving = true
        render()

        type(" a casa")

        field().assertTextEquals("Taxi")
    }

    @Test
    fun `a letter refused by a save is not told as too long`() {
        note = "a".repeat(120)
        isSaving = true
        render()

        type("s")

        composeRule.onNodeWithText(LEFT_OUT).assertDoesNotExist()
    }

    @Test
    fun `a note rewritten under its field is shown`() {
        note = "Taxi"
        render()

        note = "Menú"
        rewriteCount++
        composeRule.waitForIdle()

        field().assertTextEquals("Menú")
    }

    @Test
    fun `the warning is told politely`() {
        note = "a".repeat(120)
        render()

        type("b")

        val told: LiveRegionMode? =
            composeRule.onNodeWithText(LEFT_OUT).fetchSemanticsNode().config.getOrNull(SemanticsProperties.LiveRegion)
        assertEquals(LiveRegionMode.Polite, told)
    }

    private fun type(text: String) {
        field().performTextInput(text)
        composeRule.waitForIdle()
    }

    private fun replace(text: String) {
        field().performTextReplacement(text)
        composeRule.waitForIdle()
    }

    private fun actionOf(
        node: SemanticsNodeInteraction,
        key: SemanticsPropertyKey<AccessibilityAction<() -> Boolean>>,
    ): () -> Boolean = assertNotNull(node.fetchSemanticsNode().config[key].action)

    private fun openKeyboard() {
        val decor: View = windowOfTheSheet()
        val height: Int = (Keyboard.value * decor.resources.displayMetrics.density).roundToInt()
        val insets: WindowInsetsCompat = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, height))
            .setVisible(WindowInsetsCompat.Type.ime(), true)
            .build()
        composeRule.runOnUiThread { val _: WindowInsetsCompat = ViewCompat.dispatchApplyWindowInsets(decor, insets) }
        composeRule.waitForIdle()
    }

    private fun giveTheWindowTheFocus() {
        val observer: ViewTreeObserver = windowOfTheSheet().viewTreeObserver
        composeRule.runOnUiThread {
            ReflectionHelpers.callInstanceMethod<Unit>(
                observer,
                "dispatchOnWindowFocusChange",
                ReflectionHelpers.ClassParameter.from(Boolean::class.javaPrimitiveType, true),
            )
        }
        composeRule.waitForIdle()
    }

    private fun windowOfTheSheet(): View {
        val dialog: Dialog = checkNotNull(ShadowDialog.getLatestDialog())
        return checkNotNull(dialog.window).decorView
    }

    private fun pressBack() {
        pressBackOnTheSheet()
        composeRule.waitForIdle()
    }

    private fun bottomOf(words: String): Dp = boundsOf(words).bottom

    private fun boundsOf(words: String): DpRect = composeRule.onNodeWithText(words).getUnclippedBoundsInRoot()

    private fun field(): SemanticsNodeInteraction = composeRule.onNodeWithContentDescription("Nota")

    private fun render() {
        composeRule.setContent {
            EmmTheme(isDark = isDark) {
                colors = LocalEmmColors.current
                NoteSheet(
                    recordId = "taxi",
                    note = note,
                    isSaving = isSaving,
                    onNoteChange = { edited: String -> note = edited },
                    onClose = closedWith::add,
                    rewriteCount = rewriteCount,
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNode(isDialog()).assertExists()
    }
}
