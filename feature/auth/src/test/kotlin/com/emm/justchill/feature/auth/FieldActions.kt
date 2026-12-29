package com.emm.justchill.feature.auth

import androidx.compose.ui.autofill.FillableData
import androidx.compose.ui.autofill.createFromText
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyPress
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import android.view.KeyEvent as NativeKeyEvent

private const val NOT_A_LETTER: Int = 0

private object CtrlZ : NativeKeyEvent(0, 0, ACTION_DOWN, KEYCODE_Z, 0, META_CTRL_ON) {

    override fun getUnicodeChar(): Int = NOT_A_LETTER
}

internal fun ComposeTestRule.emailField(): SemanticsNodeInteraction =
    onNode(hasSetTextAction() and hasContentDescription("Correo"))

internal fun ComposeTestRule.passwordField(): SemanticsNodeInteraction =
    onNode(hasSetTextAction() and hasContentDescription("Contraseña"))

internal fun ComposeTestRule.inOneFrame(vararg actions: () -> Boolean) {
    runOnUiThread { actions.forEach { action: () -> Boolean -> check(action()) } }
    waitForIdle()
}

internal fun ComposeTestRule.undoTyping(field: SemanticsNodeInteraction) {
    field.performScrollTo().performClick()
    field.performKeyPress(KeyEvent(CtrlZ))
    waitForIdle()
}

internal fun SemanticsNodeInteraction.typing(text: String): () -> Boolean {
    val insert: (AnnotatedString) -> Boolean =
        checkNotNull(fetchSemanticsNode().config[SemanticsActions.InsertTextAtCursor].action)
    return { insert(AnnotatedString(text)) }
}

internal fun SemanticsNodeInteraction.beingFilledWith(text: String): () -> Boolean {
    val fill: (FillableData) -> Boolean =
        checkNotNull(fetchSemanticsNode().config[SemanticsActions.OnFillData].action)
    return { fill(checkNotNull(FillableData.createFromText(text))) }
}

internal fun SemanticsNodeInteraction.tapping(): () -> Boolean =
    checkNotNull(fetchSemanticsNode().config[SemanticsActions.OnClick].action)

internal fun SemanticsNodeInteraction.pressingDone(): () -> Boolean =
    checkNotNull(fetchSemanticsNode().config[SemanticsActions.OnImeAction].action)

internal fun SemanticsNodeInteraction.heldText(): String =
    fetchSemanticsNode().config[SemanticsProperties.InputText].text

internal fun SemanticsNodeInteraction.cursor(): TextRange =
    fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange]
