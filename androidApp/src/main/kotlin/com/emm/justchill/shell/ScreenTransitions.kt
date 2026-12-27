package com.emm.justchill.shell

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene

private const val TAB_CHANGE_MILLIS: Int = 150
private const val PUSH_MILLIS: Int = 250
private const val BACK_MILLIS: Int = 200
private const val SLIDE_WIDTH_DIVISOR: Int = 8

private typealias SceneChange = AnimatedContentTransitionScope<Scene<NavKey>>

internal enum class ScreenTransition(val transform: () -> ContentTransform) {
    TabChange(::tabChange),
    Push(::push),
    Back(::back),
}

internal object ScreenTransitions {

    val forward: SceneChange.() -> ContentTransform = { forwardFrom(initialState, targetState).transform() }

    val backward: SceneChange.() -> ContentTransform = { backwardFrom(initialState, targetState).transform() }

    val predictiveBack: SceneChange.(Int) -> ContentTransform = { backward() }
}

internal fun forwardFrom(left: Scene<NavKey>, shown: Scene<NavKey>): ScreenTransition =
    if (isTabChange(left, shown)) ScreenTransition.TabChange else ScreenTransition.Push

internal fun backwardFrom(left: Scene<NavKey>, shown: Scene<NavKey>): ScreenTransition =
    if (isTabChange(left, shown)) ScreenTransition.TabChange else ScreenTransition.Back

private fun isTabChange(left: Scene<NavKey>, shown: Scene<NavKey>): Boolean =
    left.tabPlace.isRoot && left.tabPlace.tab != shown.tabPlace.tab

private fun tabChange(): ContentTransform =
    fadeIn(tween(TAB_CHANGE_MILLIS)) togetherWith fadeOut(tween(TAB_CHANGE_MILLIS))

private fun push(): ContentTransform = fadeIn(
    tween(PUSH_MILLIS),
) + slideInHorizontally(tween(PUSH_MILLIS)) { width -> width / SLIDE_WIDTH_DIVISOR } togetherWith
    fadeOut(tween(PUSH_MILLIS))

private fun back(): ContentTransform = fadeIn(tween(BACK_MILLIS)) togetherWith
    fadeOut(tween(BACK_MILLIS)) + slideOutHorizontally(tween(BACK_MILLIS)) { width -> width / SLIDE_WIDTH_DIVISOR }
