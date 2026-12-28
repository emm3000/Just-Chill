package com.emm.justchill.feature.onboarding

import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt

private const val SMALLEST_SCALE: Float = 0.3f

internal object MarkInTheRoomLeftPolicy : MeasurePolicy {

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val (name: Measurable, mark: Measurable, promise: Measurable) = measurables
        val width: Int = constraints.maxWidth
        val asTallAsNeeded: Constraints = Constraints(maxWidth = width)
        val placedName: Placeable = name.measure(asTallAsNeeded)
        val placedPromise: Placeable = promise.measure(asTallAsNeeded)
        val textHeight: Int = placedName.height + placedPromise.height
        val height: Int = maxOf(constraints.minHeight, textHeight)
        val room: Int = height - textHeight
        val scale: Float = minOf(1f, room.toFloat() / mark.maxIntrinsicHeight(width))
        val placedMark: Placeable? = mark.takeIf { scale >= SMALLEST_SCALE }
            ?.measure(Constraints.fixedWidth((width / scale).roundToInt()))

        return layout(width, height) {
            placedName.place(0, 0)
            placedPromise.place(0, height - placedPromise.height)
            placedMark?.placeWithLayer(0, placedName.height + (room - (placedMark.height * scale).roundToInt()) / 2) {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0f)
            }
        }
    }
}
