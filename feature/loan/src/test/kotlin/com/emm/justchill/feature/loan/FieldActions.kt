package com.emm.justchill.feature.loan

import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyPress
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.justchill.core.ui.theme.EmmTheme
import org.robolectric.shadows.ShadowDialog
import android.view.KeyEvent as NativeKeyEvent

private const val NOT_A_LETTER: Int = 0
private const val LONGER_THAN_THE_WAIT_TO_TELL_MS: Long = 1_000

private object CtrlZ : NativeKeyEvent(0, 0, ACTION_DOWN, KEYCODE_Z, 0, META_CTRL_ON) {

    override fun getUnicodeChar(): Int = NOT_A_LETTER
}

internal typealias PageRule = AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity>

internal fun PageRule.show(page: @Composable () -> Unit) {
    activityRule.scenario.onActivity { activity: ComponentActivity -> activity.setContent { EmmTheme { page() } } }
    waitForIdle()
}

internal fun PageRule.nameField(): SemanticsNodeInteraction = field("Nombre")

internal fun PageRule.interestField(): SemanticsNodeInteraction = field("Porcentaje sobre el monto")

internal fun PageRule.noteField(): SemanticsNodeInteraction = field("Nota")

internal fun PageRule.messageField(): SemanticsNodeInteraction = field("Mensaje")

internal fun PageRule.type(field: SemanticsNodeInteraction, text: String) {
    field.performTextInput(text)
    waitForIdle()
}

internal fun PageRule.undoTyping(field: SemanticsNodeInteraction) {
    field.performClick()
    field.performKeyPress(KeyEvent(CtrlZ))
    waitForIdle()
}

internal fun PageRule.inOneFrame(vararg actions: () -> Boolean) {
    runOnUiThread { actions.forEach { action: () -> Boolean -> check(action()) } }
    waitForIdle()
}

internal fun goBack(): Boolean {
    checkNotNull(ShadowDialog.getLatestDialog() as? ComponentDialog).onBackPressedDispatcher.onBackPressed()
    return true
}

internal fun SemanticsNodeInteraction.shownText(): String =
    fetchSemanticsNode().config[SemanticsProperties.EditableText].text

internal fun SemanticsNodeInteraction.cursor(): TextRange =
    fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange]

internal fun PageRule.toldError(field: SemanticsNodeInteraction): String? {
    mainClock.advanceTimeBy(LONGER_THAN_THE_WAIT_TO_TELL_MS)
    return field.fetchSemanticsNode().config.getOrElseNullable(SemanticsProperties.Error) { null }
}

internal fun SemanticsNodeInteraction.typing(text: String): () -> Boolean {
    val insert: (AnnotatedString) -> Boolean =
        checkNotNull(fetchSemanticsNode().config[SemanticsActions.InsertTextAtCursor].action)
    return { insert(AnnotatedString(text)) }
}

internal fun SemanticsNodeInteraction.tapping(): () -> Boolean =
    checkNotNull(fetchSemanticsNode().config[SemanticsActions.OnClick].action)

internal fun SemanticsNodeInteraction.pressingDone(): () -> Boolean =
    checkNotNull(fetchSemanticsNode().config[SemanticsActions.OnImeAction].action)

private fun PageRule.field(label: String): SemanticsNodeInteraction =
    onNode(hasSetTextAction() and hasContentDescription(label))
