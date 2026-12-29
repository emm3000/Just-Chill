package com.emm.justchill.feature.transaction

import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyPress
import androidx.compose.ui.text.AnnotatedString
import android.view.KeyEvent as NativeKeyEvent

private const val NOT_A_LETTER: Int = 0

private object CtrlZ : NativeKeyEvent(0, 0, ACTION_DOWN, KEYCODE_Z, 0, META_CTRL_ON) {

    override fun getUnicodeChar(): Int = NOT_A_LETTER
}

internal fun ComposeTestRule.undoTypingIn(field: SemanticsNodeInteraction) {
    field.performClick()
    field.performKeyPress(KeyEvent(CtrlZ))
    waitForIdle()
}

internal fun ComposeTestRule.inOneFrame(vararg actions: () -> Boolean) {
    runOnUiThread { actions.forEach { action: () -> Boolean -> check(action()) } }
    waitForIdle()
}

internal fun SemanticsNodeInteraction.shownText(): String =
    fetchSemanticsNode().config[SemanticsProperties.EditableText].text

internal fun SemanticsNodeInteraction.typing(letter: String): () -> Boolean {
    val insert: (AnnotatedString) -> Boolean =
        checkNotNull(fetchSemanticsNode().config[SemanticsActions.InsertTextAtCursor].action)
    return { insert(AnnotatedString(letter)) }
}

internal fun SemanticsNodeInteraction.tapping(): () -> Boolean =
    checkNotNull(fetchSemanticsNode().config[SemanticsActions.OnClick].action)
