package com.emm.justchill.feature.home.search.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay

private const val SETTLED_AFTER_MS: Long = 1_500L

@Composable
internal fun TextAnnouncedWhenStable(
    spoken: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    var told: String? by rememberSaveable { mutableStateOf(null) }

    LaunchedEffect(spoken) {
        if (told != spoken) delay(SETTLED_AFTER_MS)
        told = spoken
    }

    Column(
        modifier = modifier.semantics(mergeDescendants = true) {
            liveRegion = LiveRegionMode.Polite
            told?.let { settled: String -> contentDescription = settled }
        },
    ) {
        Column(modifier = Modifier.semantics { hideFromAccessibility() }, content = content)
    }
}
