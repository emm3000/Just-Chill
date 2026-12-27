package com.emm.justchill.core.ui.navigation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.emm.justchill.core.presentation.mvi.UiEffect
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

private data class ProbeEffect(val name: String) : UiEffect

private class ScreenLifecycle : LifecycleOwner {
    override val lifecycle: LifecycleRegistry = LifecycleRegistry(this)
}

@RunWith(RobolectricTestRunner::class)
class EffectsWhenResumedTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val screen = ScreenLifecycle()
    private val channel: Channel<ProbeEffect> = Channel(Channel.BUFFERED)
    private val effects: Flow<ProbeEffect> = channel.receiveAsFlow()
    private val handled: MutableList<String> = mutableListOf()

    @Test
    fun `an effect sent while the screen is not resumed is handled once, when it resumes`() {
        moveTo(Lifecycle.State.STARTED)
        render { effect -> handled += effect.name }

        send("exit")
        val whileStarted: List<String> = handled.toList()
        moveTo(Lifecycle.State.RESUMED)
        moveTo(Lifecycle.State.STARTED)
        moveTo(Lifecycle.State.RESUMED)

        assertEquals(
            emptyList(),
            whileStarted,
            "AppNavigator refuses an exit that comes this early",
        )
        assertEquals(listOf("exit"), handled)
    }

    @Test
    fun `a message on screen survives a pause and does not hold back the next effect`() {
        val messageDismissed: CompletableDeferred<Unit> = CompletableDeferred()
        moveTo(Lifecycle.State.RESUMED)
        render { effect ->
            if (effect.name == "message") messageDismissed.await()
            handled += effect.name
        }

        send("message")
        send("exit")
        moveTo(Lifecycle.State.STARTED)
        messageDismissed.complete(Unit)
        composeRule.waitForIdle()

        assertEquals(listOf("exit", "message"), handled)
    }

    private fun render(onEffect: suspend (ProbeEffect) -> Unit) {
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides screen) { EffectsWhenResumed(effects, onEffect) }
        }
        composeRule.waitForIdle()
    }

    private fun send(name: String) {
        composeRule.runOnIdle { channel.trySend(ProbeEffect(name)) }
        composeRule.waitForIdle()
    }

    private fun moveTo(state: Lifecycle.State) {
        composeRule.runOnUiThread { screen.lifecycle.currentState = state }
        composeRule.waitForIdle()
    }
}
