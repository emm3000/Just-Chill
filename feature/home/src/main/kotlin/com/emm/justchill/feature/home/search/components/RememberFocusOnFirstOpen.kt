package com.emm.justchill.feature.home.search.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester

@Composable
internal fun rememberFocusOnFirstOpen(): FocusRequester {
    val focusRequester: FocusRequester = remember { FocusRequester() }
    var hasTakenFocus: Boolean by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(focusRequester) {
        if (!hasTakenFocus) focusRequester.requestFocus()
        hasTakenFocus = true
    }
    return focusRequester
}
