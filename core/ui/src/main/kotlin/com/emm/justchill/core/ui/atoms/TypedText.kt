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
class TypedText internal constructor(startingText: String, startingSelection: TextRange) {

    internal val state: TextFieldState = TextFieldState(startingText, startingSelection)

    internal var canChange: (from: String, to: String) -> Boolean = { _, _ -> true }

    internal var onTextChange: (String) -> Unit = {}

    internal var onRefuse: (String) -> Unit = {}

    private var toldText: String = startingText

    private val refusedTexts: Channel<String> = Channel(Channel.CONFLATED)

    internal val refusal: InputTransformation = InputTransformation {
        val from: String = originalText.toString()
        val to: String = toString()
        if (to != from && !canChange(from, to)) {
            revertAllChanges()
            refusedTexts.trySend(to)
        }
    }

    val text: String
        get() = state.text.toString()

    internal suspend fun tellEveryChange(): Unit = coroutineScope {
        launch {
            for (refused: String in refusedTexts) {
                tell()
                onRefuse(refused)
            }
        }
        snapshotFlow { text }.collect { tell() }
    }

    private fun tell() {
        val current: String = text
        if (current == toldText) return
        toldText = current
        onTextChange(current)
    }
}

@Composable
fun rememberTypedText(
    recordId: String,
    startingText: String,
    onTextChange: (String) -> Unit,
    canChange: (from: String, to: String) -> Boolean = { _, _ -> true },
    onRefuse: (String) -> Unit = {},
): TypedText {
    val typed: TypedText = rememberSaveable(recordId, saver = selectionSaver(recordId, startingText)) {
        TypedText(startingText, TextRange(startingText.length))
    }
    SideEffect {
        typed.canChange = canChange
        typed.onTextChange = onTextChange
        typed.onRefuse = onRefuse
    }
    LaunchedEffect(typed) { typed.tellEveryChange() }
    return typed
}

private fun selectionSaver(recordId: String, startingText: String): Saver<TypedText, Any> = listSaver(
    save = { typed: TypedText -> listOf(recordId, typed.state.selection.start, typed.state.selection.end) },
    restore = { (savedId: Any, start: Any, end: Any) ->
        if (savedId == recordId) TypedText(startingText, TextRange(start as Int, end as Int)) else null
    },
)
