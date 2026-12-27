package com.emm.justchill.shell

import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.ObserverHandle
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.navigation3.runtime.NavKey
import org.robolectric.Shadows.shadowOf

internal class RecreatedOnLanding(private val composeRule: ComposeContentTestRule) {

    private var registry: SaveableStateRegistry? by mutableStateOf(SaveableStateRegistry(emptyMap()) { true })

    fun setContent(content: @Composable () -> Unit) {
        composeRule.setContent {
            registry?.let { current -> CompositionLocalProvider(LocalSaveableStateRegistry provides current, content) }
        }
    }

    fun recreateBeforeDrawing(landing: NavKey, leave: () -> Unit) {
        var hasLanded: Boolean = false
        val observer: ObserverHandle = Snapshot.registerApplyObserver { changed, _ ->
            if (changed.any { state -> state.hasOnTop(landing) }) hasLanded = true
        }
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
        leave()
        composeRule.waitUntil(LANDING_TIMEOUT_MILLIS) {
            composeRule.runOnUiThread { shadowOf(Looper.getMainLooper()).idle() }
            composeRule.mainClock.advanceTimeBy(0, ignoreFrameDuration = true)
            hasLanded
        }
        observer.dispose()
        recreate()
    }

    private fun recreate() {
        val saved: Map<String, List<Any?>> = composeRule.runOnUiThread {
            checkNotNull(registry).performSave().also { registry = null }
        }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        composeRule.runOnUiThread { registry = SaveableStateRegistry(saved) { true } }
        composeRule.waitForIdle()
    }

    private companion object {
        const val LANDING_TIMEOUT_MILLIS: Long = 5_000L
    }
}

private fun Any.hasOnTop(route: NavKey): Boolean = this is SnapshotStateList<*> && lastOrNull() == route
