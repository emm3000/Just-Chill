package com.emm.justchill.shell

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.justchill.core.domain.shared.RemoteWriteMutex
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeed
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeeds
import com.emm.justchill.core.preferences.AppPreferences
import com.russhwolf.settings.Settings
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

private const val FIRST_SPEND: String = "Anotar mi primer gasto"

@RunWith(RobolectricTestRunner::class)
class FirstUseSurvivalTest {

    private val documentPicker = DocumentPicker()

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            single { LedgerSeeds(listOf(LedgerSeed(accounts = emptySet(), categories = emptySet()))) }
        },
    )

    @get:Rule(order = 1)
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    @Before
    fun forgetEveryPreference() {
        host.get<AppPreferences>().firstLaunchSeen = false
        host.get<Settings>().clear()
    }

    @Test
    fun `a copy that lands before the process dies opens on the movements from a cold start`() {
        val _: Map<String, List<Any?>> = landInTheBackgroundThenDie()

        showProcess(AppProcess(savedState = emptyMap()))

        assertOnTheMovements()
    }

    @Test
    fun `a copy that lands before the process dies opens on the movements from the saved state`() {
        val savedState: Map<String, List<Any?>> = landInTheBackgroundThenDie()

        showProcess(AppProcess(savedState))

        assertOnTheMovements()
    }

    @Test
    fun `a copy that lands while the activity is recreated opens on the movements`() {
        showTheApp()
        val restoreGate: CompletableDeferred<Unit> = holdTheRestore()
        pickACopy()
        composeRule.waitForIdle()
        assertEquals(emptyList(), movements())

        composeRule.activityRule.scenario.recreate()
        restoreGate.complete(Unit)
        waitUntilLanded()
        showTheApp()

        assertOnTheMovements()
    }

    private fun landInTheBackgroundThenDie(): Map<String, List<Any?>> {
        val process = AppProcess(savedState = emptyMap())
        showProcess(process)
        val restoreGate: CompletableDeferred<Unit> = holdTheRestore()
        pickACopy()
        val savedState: Map<String, List<Any?>> = composeRule.runOnUiThread { process.leave() }
        restoreGate.complete(Unit)
        waitUntilLanded()
        composeRule.runOnUiThread {
            composeRule.activity.setContent { }
            process.viewModelStore.clear()
        }
        composeRule.waitForIdle()
        return savedState
    }

    private fun holdTheRestore(): CompletableDeferred<Unit> {
        val gate: CompletableDeferred<Unit> = CompletableDeferred()
        CoroutineScope(Dispatchers.Unconfined).launch(start = CoroutineStart.UNDISPATCHED) {
            host.get<RemoteWriteMutex>().withLock { gate.await() }
        }
        return gate
    }

    private fun pickACopy() {
        val document = HeldDocument(id = "msf:1", json = copyFile("snapshot-v6.json"))
        composeRule.onNodeWithText("Ya tengo una copia").performClick()
        composeRule.waitUntilOpen(documentPicker)
        composeRule.runOnUiThread { documentPicker.pick(document) }
        composeRule.finishReading(document)
        composeRule.waitForIdle()
    }

    private fun waitUntilLanded() {
        composeRule.waitUntil {
            composeRule.waitForIdle()
            movements() == listOf("tx-1")
        }
        composeRule.waitForIdle()
    }

    private fun assertOnTheMovements() {
        composeRule.waitForIdle()
        composeRule.onNodeWithText(FIRST_SPEND).assertDoesNotExist()
        composeRule.tab("Movimientos").assertIsSelected()
    }

    private fun movements(): List<String> =
        runBlocking { host.get<SnapshotStore>().export() }.transactions.map { it.transactionId.value }

    private fun showTheApp() {
        composeRule.activityRule.scenario.onActivity { activity: ComponentActivity ->
            activity.setContent { KoinIsolatedContext(host.app) { documentPicker.Provide { AppNavHost() } } }
        }
    }

    private fun showProcess(process: AppProcess) {
        composeRule.activityRule.scenario.onActivity { activity: ComponentActivity ->
            process.resume()
            activity.setContent {
                CompositionLocalProvider(
                    LocalSaveableStateRegistry provides process.savedValues,
                    LocalViewModelStoreOwner provides process,
                    LocalLifecycleOwner provides process,
                ) {
                    KoinIsolatedContext(host.app) { documentPicker.Provide { AppNavHost() } }
                }
            }
        }
        composeRule.waitForIdle()
    }

    private class AppProcess(savedState: Map<String, List<Any?>>) :
        ViewModelStoreOwner,
        LifecycleOwner {

        val savedValues: SaveableStateRegistry = SaveableStateRegistry(savedState) { true }

        override val viewModelStore: ViewModelStore = ViewModelStore()

        override val lifecycle: LifecycleRegistry = LifecycleRegistry(this)

        fun resume() {
            lifecycle.currentState = Lifecycle.State.RESUMED
        }

        fun leave(): Map<String, List<Any?>> {
            lifecycle.currentState = Lifecycle.State.CREATED
            return savedValues.performSave()
        }
    }
}
