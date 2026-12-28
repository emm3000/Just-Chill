package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.text.TextRange
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@Stable
internal class TypedText(startingText: String, startingSelection: TextRange) {

    val state: TextFieldState = TextFieldState(startingText, startingSelection)

    var canChange: (from: String, to: String) -> Boolean = { _, _ -> true }

    var onTextChange: (String) -> Unit = {}

    private var toldText: String = startingText

    private val refusedTexts: Channel<String> = Channel(Channel.CONFLATED)

    val refusal: InputTransformation = InputTransformation {
        val from: String = originalText.toString()
        val to: String = toString()
        if (to != from && !canChange(from, to)) {
            revertAllChanges()
            refusedTexts.trySend(to)
        }
    }

    fun tell() {
        val text: String = state.text.toString()
        if (text == toldText) return
        toldText = text
        onTextChange(text)
    }

    suspend fun tellEveryChange(): Unit = coroutineScope {
        launch {
            for (refused: String in refusedTexts) {
                tell()
                onTextChange(refused)
            }
        }
        snapshotFlow { state.text.toString() }.collect { tell() }
    }
}

@Composable
internal fun rememberTypedText(
    startingText: String,
    canChange: (from: String, to: String) -> Boolean,
    onTextChange: (String) -> Unit,
): TypedText {
    val typed: TypedText = rememberSaveable(saver = selectionSaver(startingText)) {
        TypedText(startingText, TextRange(startingText.length))
    }
    SideEffect {
        typed.canChange = canChange
        typed.onTextChange = onTextChange
    }
    LaunchedEffect(typed) { typed.tellEveryChange() }
    return typed
}

private fun selectionSaver(startingText: String): Saver<TypedText, Any> = listSaver(
    save = { typed: TypedText -> listOf(typed.state.selection.start, typed.state.selection.end) },
    restore = { (start: Int, end: Int) -> TypedText(startingText, TextRange(start, end)) },
)
