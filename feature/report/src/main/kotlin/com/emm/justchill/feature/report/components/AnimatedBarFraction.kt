package com.emm.justchill.feature.report.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember

private const val BAR_GROWTH_MS: Int = 300
private const val BAR_STAGGER_MS: Int = 50

@Composable
internal fun animatedBarFraction(target: Float, index: Int): Float {
    val fraction: Animatable<Float, AnimationVector1D> = remember { Animatable(0f) }
    LaunchedEffect(target) {
        fraction.animateTo(
            targetValue = target.coerceIn(0f, 1f),
            animationSpec = tween(durationMillis = BAR_GROWTH_MS, delayMillis = index * BAR_STAGGER_MS),
        )
    }
    return fraction.value
}
