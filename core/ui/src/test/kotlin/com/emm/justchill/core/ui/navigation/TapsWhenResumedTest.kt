package com.emm.justchill.core.ui.navigation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.emm.justchill.core.presentation.mvi.UiIntent
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

private data class ProbeIntent(val name: String) : UiIntent

private class PageLifecycle : LifecycleOwner {
    override val lifecycle: LifecycleRegistry = LifecycleRegistry(this)
}

@RunWith(RobolectricTestRunner::class)
class TapsWhenResumedTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val page: PageLifecycle = PageLifecycle()
    private val handled: MutableList<String> = mutableListOf()
    private lateinit var onTap: (ProbeIntent) -> Unit

    @Test
    fun `a tap on a page that is leaving is dropped for good`() {
        render()
        moveTo(Lifecycle.State.STARTED)

        tap("person")
        moveTo(Lifecycle.State.RESUMED)

        assertEquals(emptyList(), handled)
    }

    @Test
    fun `a tap on a resumed page is handled at once`() {
        render()
        moveTo(Lifecycle.State.STARTED)
        moveTo(Lifecycle.State.RESUMED)

        tap("person")

        assertEquals(listOf("person"), handled)
    }

    private fun render() {
        moveTo(Lifecycle.State.RESUMED)
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides page) {
                onTap = rememberTapsWhenResumed { tap -> handled += tap.name }
            }
        }
        composeRule.waitForIdle()
    }

    private fun tap(name: String) {
        composeRule.runOnIdle { onTap(ProbeIntent(name)) }
    }

    private fun moveTo(state: Lifecycle.State) {
        composeRule.runOnUiThread { page.lifecycle.currentState = state }
        composeRule.waitForIdle()
    }
}
