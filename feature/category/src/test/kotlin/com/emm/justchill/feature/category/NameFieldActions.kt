package com.emm.justchill.feature.category

import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.activity.ComponentActivity
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyPress
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.test.ext.junit.rules.ActivityScenarioRule
import kotlin.test.assertNotNull
import android.view.KeyEvent as NativeKeyEvent

private const val NOT_A_LETTER: Int = 0

private object CtrlZ : NativeKeyEvent(0, 0, ACTION_DOWN, KEYCODE_Z, 0, META_CTRL_ON) {

    override fun getUnicodeChar(): Int = NOT_A_LETTER
}

internal typealias PageRule = AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity>

internal fun PageRule.nameField(): SemanticsNodeInteraction = field("Nombre")

internal fun PageRule.field(label: String): SemanticsNodeInteraction =
    onNode(hasSetTextAction() and hasContentDescription(label))

internal fun SemanticsNodeInteraction.shownText(): String =
    fetchSemanticsNode().config[SemanticsProperties.EditableText].text

internal fun SemanticsNodeInteraction.cursor(): TextRange =
    fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange]

internal fun SemanticsNodeInteraction.typing(letter: String): () -> Boolean {
    val insert: (AnnotatedString) -> Boolean =
        checkNotNull(fetchSemanticsNode().config[SemanticsActions.InsertTextAtCursor].action)
    return { insert(AnnotatedString(letter)) }
}

internal fun SemanticsNodeInteraction.replacingWith(text: String): () -> Boolean {
    val replace: (AnnotatedString) -> Boolean =
        checkNotNull(fetchSemanticsNode().config[SemanticsActions.SetText].action)
    return { replace(AnnotatedString(text)) }
}

internal fun SemanticsNodeInteraction.tapping(): () -> Boolean =
    checkNotNull(fetchSemanticsNode().config[SemanticsActions.OnClick].action)

internal fun SemanticsNodeInteraction.pressingDone(): () -> Boolean =
    checkNotNull(fetchSemanticsNode().config[SemanticsActions.OnImeAction].action)

internal fun PageRule.inOneFrame(vararg actions: () -> Boolean) {
    runOnUiThread { actions.forEach { action: () -> Boolean -> check(action()) } }
    waitForIdle()
}

internal fun PageRule.undoTyping() {
    nameField().performClick()
    nameField().performKeyPress(KeyEvent(CtrlZ))
    waitForIdle()
}

internal fun PageRule.openKeyboard(): InputConnection {
    nameField().performClick()
    val view: View = (nameField().fetchSemanticsNode().root as ViewRootForTest).view
    return assertNotNull(runOnUiThread { view.onCreateInputConnection(EditorInfo()) })
}
