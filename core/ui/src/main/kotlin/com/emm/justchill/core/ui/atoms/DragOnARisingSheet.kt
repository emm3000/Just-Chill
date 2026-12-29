package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private const val STILL_FINGER_MILLIS: Long = 40

@Composable
internal fun Modifier.dragOnARisingSheet(sheetState: SheetState): Modifier {
    val scope: CoroutineScope = rememberCoroutineScope()
    val sheet: RisingSheet = remember(sheetState, scope) { RisingSheet(sheetState, scope) }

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
            if (pastSlop > 0f && !sheet.isLeaving) {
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

private class RisingSheet(private val sheetState: SheetState, private val scope: CoroutineScope) :
    NestedScrollConnection {

    val dispatcher: NestedScrollDispatcher = NestedScrollDispatcher()

    val hasSettledUp: Boolean
        get() = sheetState.currentValue != SheetValue.Hidden

    val isLeaving: Boolean
        get() = sheetState.isAnimationRunning && sheetState.targetValue == SheetValue.Hidden

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput && available.y > 0f) stopRising()
        return Offset.Zero
    }

    fun moveBy(delta: Float) {
        stopRising()
        dispatcher.dispatchPostScroll(
            consumed = Offset.Zero,
            available = Offset(x = 0f, y = delta),
            source = NestedScrollSource.UserInput,
        )
    }

    fun letGo(velocity: Float) {
        scope.launch {
            dispatcher.dispatchPostFling(consumed = Velocity.Zero, available = Velocity(x = 0f, y = velocity))
        }
    }

    private fun stopRising() {
        if (hasSettledUp || isLeaving || !sheetState.isAnimationRunning) return
        val newerAnimation: Job = scope.launch(start = CoroutineStart.UNDISPATCHED) { sheetState.show() }
        newerAnimation.cancel()
    }
}
