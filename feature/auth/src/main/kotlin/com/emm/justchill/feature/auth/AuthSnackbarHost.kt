package com.emm.justchill.feature.auth

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.ui.atoms.EmmSnackbarHost
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import kotlin.math.roundToInt

private const val MAX_STEP_FRACTION: Float = 0.45f

@Composable
internal fun AuthSnackbarHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    EmmSnackbarHost(
        hostState = hostState,
        modifier = modifier.leavingRoomForTheField(verticalSpace = LocalEmmSpacing.current.s2),
    )
}

private fun Modifier.leavingRoomForTheField(verticalSpace: Dp): Modifier = layout { measurable, constraints ->
    val verticalSpacePx: Int = verticalSpace.roundToPx()
    val maxHeight: Int = (constraints.maxHeight * MAX_STEP_FRACTION).roundToInt() - 2 * verticalSpacePx
    val message: Placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = maxHeight.coerceAtLeast(0)))
    val spaceWhileShown: Int = if (message.height == 0) 0 else verticalSpacePx
    layout(message.width, message.height + 2 * spaceWhileShown) { message.place(0, spaceWhileShown) }
}
