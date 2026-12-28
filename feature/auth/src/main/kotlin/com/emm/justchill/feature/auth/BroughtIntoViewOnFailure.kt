package com.emm.justchill.feature.auth

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier

@Composable
internal fun Modifier.broughtIntoViewOnFailure(failure: String?, failureCount: Int): Modifier {
    val requester: BringIntoViewRequester = remember { BringIntoViewRequester() }

    LaunchedEffect(failureCount) {
        if (failure != null) {
            withFrameNanos {}
            requester.bringIntoView()
        }
    }
    return bringIntoViewRequester(requester)
}
