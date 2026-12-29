package com.emm.justchill.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.koin.compose.KoinIsolatedContext
import org.koin.core.KoinApplication

internal class PausableHost : LifecycleOwner {

    override val lifecycle: LifecycleRegistry = LifecycleRegistry(this)

    @Composable
    fun Content(app: KoinApplication) {
        CompositionLocalProvider(LocalLifecycleOwner provides this) {
            KoinIsolatedContext(app) { AppNavHost() }
        }
    }

    fun resume() {
        lifecycle.currentState = Lifecycle.State.RESUMED
    }

    fun pause() {
        lifecycle.currentState = Lifecycle.State.STARTED
    }
}

internal fun ComposeContentTestRule.openTheAppOn(phone: PausableHost, app: KoinApplication) {
    runOnUiThread(phone::resume)
    setContent { phone.Content(app) }
}
