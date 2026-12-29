package com.emm.justchill.core.ui.atoms

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextRange

@Composable
fun rememberTypedPassword(startingText: String, onTextChange: (String) -> Unit): TypedText {
    val typed: TypedText = remember {
        TypedText(startingText, TextRange(startingText.length), takenRewriteCount = 0)
    }
    SideEffect { typed.onTextChange = onTextChange }
    LaunchedEffect(typed) { typed.tellEveryChange() }
    return typed
}
