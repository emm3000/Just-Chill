package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import kotlinx.coroutines.delay

internal const val NOTICEABLE_WAIT_MS: Long = 300

private val RingStroke: Dp = 2.dp

@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    var isWaitNoticeable: Boolean by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(NOTICEABLE_WAIT_MS)
        isWaitNoticeable = true
    }

    Box(contentAlignment = Alignment.Center, modifier = modifier.fillMaxSize()) {
        if (isWaitNoticeable) {
            CircularProgressIndicator(
                color = LocalEmmColors.current.textSecondary,
                strokeWidth = RingStroke,
                modifier = Modifier
                    .size(LocalEmmSpacing.current.s6)
                    .semantics {
                        contentDescription = "Cargando"
                        liveRegion = LiveRegionMode.Polite
                    },
            )
        }
    }
}

@PreviewAtom
@Composable
private fun LoadingStatePreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            LoadingState()
        }
    }
}
