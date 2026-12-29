package com.emm.justchill.core.ui.navigation

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.unit.Density

internal class Finger(val id: Long, val positionOnScreen: Offset, val uptimeMillis: Long)

internal class SecondTap(private val limits: ViewConfiguration, density: Density) {

    private val touchTarget: Size = with(density) { limits.minimumTouchTargetSize.toSize() }
    private var secondDown: Finger? = null

    fun onDown(finger: Finger, lastLift: LiftedFinger?, page: Any?) {
        if (repeatsOnAnotherPage(finger, lastLift, page)) {
            secondDown = finger
        } else if (secondDown?.id == finger.id) {
            secondDown = null
        }
    }

    fun endsWith(lift: Finger): Boolean {
        val down: Finger = secondDown ?: return false
        return down.id == lift.id &&
            lift.uptimeMillis - down.uptimeMillis < limits.longPressTimeoutMillis &&
            (lift.positionOnScreen - down.positionOnScreen).getDistance() <= limits.touchSlop
    }

    private fun repeatsOnAnotherPage(down: Finger, lastLift: LiftedFinger?, page: Any?): Boolean {
        if (lastLift == null || lastLift.page == page) return false
        val first: Finger = lastLift.finger
        val samePlace: Rect = Rect(first.positionOnScreen - touchTarget.center, touchTarget)
        val isInTime: Boolean = down.uptimeMillis - first.uptimeMillis <= limits.doubleTapTimeoutMillis
        return isInTime && down.positionOnScreen in samePlace
    }
}
