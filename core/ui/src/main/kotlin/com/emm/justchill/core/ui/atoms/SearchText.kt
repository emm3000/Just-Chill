package com.emm.justchill.core.ui.atoms

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

private const val SEARCH: String = "search"

@Composable
fun rememberSearchText(): TypedText {
    var kept: String by rememberSaveable { mutableStateOf("") }
    return rememberTypedText(recordId = SEARCH, startingText = kept, onTextChange = { text: String -> kept = text })
}
