package com.emm.justchill.shell

import android.content.Context
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityManager.TouchExplorationStateChangeListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

@Composable
internal fun rememberIsTalkBackOn(): Boolean {
    val context: Context = LocalContext.current
    val manager: AccessibilityManager = remember(context) { context.getSystemService(AccessibilityManager::class.java) }
    var isOn: Boolean by remember(manager) { mutableStateOf(manager.isTouchExplorationEnabled) }

    DisposableEffect(manager) {
        val listener = TouchExplorationStateChangeListener { isEnabled -> isOn = isEnabled }
        manager.addTouchExplorationStateChangeListener(listener)
        isOn = manager.isTouchExplorationEnabled
        onDispose { manager.removeTouchExplorationStateChangeListener(listener) }
    }
    return isOn
}
