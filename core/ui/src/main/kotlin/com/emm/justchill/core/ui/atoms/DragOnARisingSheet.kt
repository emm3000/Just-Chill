package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollDispatcher
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val STILL_FINGER_MILLIS: Long = 40
private val FlingFromPerSecond: Dp = 125.dp

@Composable
internal fun Modifier.dragOnARisingSheet(sheetState: SheetState, isDismissible: Boolean): Modifier {
    val scope: CoroutineScope = rememberCoroutineScope()
    val flingFromPxPerSecond: Float = with(LocalDensity.current) { FlingFromPerSecond.toPx() }
    val sheet: RisingSheet = remember(sheetState, scope, flingFromPxPerSecond) {
        RisingSheet(sheetState, scope, flingFromPxPerSecond)
    }

    LaunchedEffect(sheet, isDismissible) { sheet.allowDrag(isDismissible) }
    LaunchedEffect(sheet) { sheet.dropTheHoldWheneverItLeaves() }

    return nestedScroll(sheet, sheet.dispatcher).pointerInput(sheet) {
        awaitEachGesture {
            val down: PointerInputChange = awaitFirstDown(requireUnconsumed = false)
            if (!sheet.hasSettledUp) dragDown(down, sheet)
        }
    }
}

private suspend fun AwaitPointerEventScope.dragDown(down: PointerInputChange, sheet: RisingSheet) {
    var travel: Float = 0f
    val start: PointerInputChange =
        awaitVerticalTouchSlopOrCancellation(down.id) { change: PointerInputChange, pastSlop: Float ->
            if (pastSlop > 0f && sheet.isDragAllowed) {
                change.consume()
                travel = pastSlop
            }
        } ?: return

    val finger = VelocityTracker()
    var lastMoveMillis: Long = start.uptimeMillis
    finger.addPosition(lastMoveMillis, Offset(x = 0f, y = travel))
    sheet.moveBy(travel)
    val isLifted: Boolean = verticalDrag(start.id) { change: PointerInputChange ->
        val delta: Float = change.positionChange().y
        change.consume()
        travel += delta
        lastMoveMillis = change.uptimeMillis
        finger.addPosition(lastMoveMillis, Offset(x = 0f, y = travel))
        sheet.moveBy(delta)
    }
    val stillMillis: Long = currentEvent.changes.maxOf(PointerInputChange::uptimeMillis) - lastMoveMillis
    val isFlung: Boolean = isLifted && stillMillis <= STILL_FINGER_MILLIS
    sheet.letGo(if (isFlung) finger.calculateVelocity().y else 0f)
}

private class RisingSheet(
    private val sheetState: SheetState,
    private val scope: CoroutineScope,
    private val flingFromPxPerSecond: Float,
) : NestedScrollConnection {

    val dispatcher: NestedScrollDispatcher = NestedScrollDispatcher()

    val hasSettledUp: Boolean
        get() = sheetState.currentValue != SheetValue.Hidden

    private val isRising: Boolean
        get() = !hasSettledUp && sheetState.isAnimationRunning && sheetState.targetValue != SheetValue.Hidden

    private val isLeaving: Boolean
        get() = sheetState.isAnimationRunning && sheetState.targetValue == SheetValue.Hidden

    var isDragAllowed: Boolean = false
        private set

    private var isHeld: Boolean = false
    private var isStopped: Boolean = false

    fun allowDrag(isAllowed: Boolean) {
        isDragAllowed = isAllowed
        if (isAllowed || !isStopped || hasSettledUp) return
        isHeld = false
        scope.launch { sheetState.show() }
    }

    suspend fun dropTheHoldWheneverItLeaves() {
        snapshotFlow { isLeaving }.collect { leaves: Boolean -> if (leaves) isHeld = false }
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput && available.y > 0f) take()
        return Offset.Zero
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        if (hasSettledUp) return Velocity.Zero
        letGo(available.y)
        snapshotFlow { hasSettledUp }.first { isUp: Boolean -> isUp }
        return available
    }

    fun moveBy(delta: Float) {
        take()
        if (!isHeld) return
        dispatcher.dispatchPostScroll(
            consumed = Offset.Zero,
            available = Offset(x = 0f, y = delta),
            source = NestedScrollSource.UserInput,
        )
    }

    fun letGo(velocity: Float) {
        if (!isHeld) return
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            settle(velocity)
            dispatcher.dispatchPostFling(consumed = Velocity.Zero, available = Velocity.Zero)
        }
    }

    private fun take() {
        if (!isDragAllowed || !isRising) return
        isHeld = true
        isStopped = true
        val newerAnimation: Job = scope.launch(start = CoroutineStart.UNDISPATCHED) { sheetState.show() }
        newerAnimation.cancel()
    }

    private suspend fun settle(velocity: Float) {
        isHeld = false
        val isFalling: Boolean = when {
            abs(velocity) >= flingFromPxPerSecond -> velocity > 0f
            else -> sheetState.targetValue == SheetValue.Hidden
        }
        if (isFalling) sheetState.hide() else sheetState.show()
    }
}
