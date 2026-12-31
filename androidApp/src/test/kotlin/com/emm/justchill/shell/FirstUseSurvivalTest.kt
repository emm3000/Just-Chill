package com.emm.justchill.shell

import android.content.SharedPreferences
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.justchill.core.GoogleScreen
import com.emm.justchill.core.backup.DefaultSnapshotFileReader
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.DriveCopies
import com.emm.justchill.core.domain.shared.backup.SnapshotFile
import com.emm.justchill.core.domain.shared.backup.SnapshotFileReader
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeed
import com.emm.justchill.core.domain.shared.backup.preview.LedgerSeeds
import com.emm.justchill.core.preferences.AppPreferences
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeDriveCopies
import com.emm.justchill.feature.profile.drive.GoogleDriveAccess
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import kotlin.test.Test
import kotlin.test.assertEquals

private const val FIRST_SPEND: String = "Anotar mi primer gasto"
private const val OF_ANOTHER_PHONE: String = "De otro teléfono, o de antes de reinstalar"
private const val FROM_DRIVE: String = "Desde Google Drive"

@RunWith(RobolectricTestRunner::class)
class FirstUseSurvivalTest {

    private val documentPicker = DocumentPicker()
    private val google = GoogleScreen()
    private val drive = FakeDriveCopies()

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            single { LedgerSeeds(listOf(LedgerSeed(accounts = emptySet(), categories = emptySet()))) }
            single { HeldCopy(reader = get<DefaultSnapshotFileReader>()) }
            factory<SnapshotFileReader> { get<HeldCopy>() }
            single<GoogleDriveAccess> { google }
            single<DriveCopies> { drive }
            single<BackupAvailability> { FakeBackupAvailability(isAvailable = true) }
        },
    )

    @get:Rule(order = 1)
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    @Before
    fun forgetEveryPreference() {
        host.get<AppPreferences>().firstLaunchSeen = false
        host.get<SharedPreferences>().edit { clear() }
    }

    @Test
    fun `a copy that lands before the process dies opens on the movements from a cold start`() {
        val _: Map<String, List<Any?>> = landInTheBackgroundThenDie()

        showProcess(AppProcess(savedState = emptyMap()))

        assertOnTheMovements()
    }

    @Test
    fun `a copy that lands before the process dies is behind the page that brought it from the saved state`() {
        val savedState: Map<String, List<Any?>> = landInTheBackgroundThenDie()

        showProcess(AppProcess(savedState))
        composeRule.onNodeWithContentDescription("Volver").performClick()

        assertOnTheMovements()
    }

    @Test
    fun `a copy that lands while the activity is recreated opens on the movements`() {
        showTheApp()
        pickACopy()
        assertEquals(emptyList(), movements())

        composeRule.activityRule.scenario.recreate()
        host.get<HeldCopy>().release()
        waitUntilLanded()
        showTheApp()

        assertOnTheMovements()
    }

    @Test
    fun `the permission given after the process dies shows the copies on the page that asked for it`() {
        runBlocking { drive.save("another-phone-2026-08-14T15:00:00Z.json.gz", byteArrayOf()) }
        val savedState: Map<String, List<Any?>> = dieUnderTheScreenOfGoogle()

        showProcess(AppProcess(savedState))
        google.isPermissionGiven = true
        composeRule.runOnUiThread { documentPicker.cancel() }

        composeRule.waitUntilDrawn(hasText("14 ago, 10:00") and hasText(OF_ANOTHER_PHONE) and hasClickAction())
    }

    @Test
    fun `the permission refused after the process dies leaves the page ready to go on`() {
        val savedState: Map<String, List<Any?>> = dieUnderTheScreenOfGoogle()

        showProcess(AppProcess(savedState))
        composeRule.runOnUiThread { documentPicker.cancel() }

        composeRule.waitUntilDrawn(hasText(FROM_DRIVE) and hasClickAction())
        composeRule.onNodeWithText("Desde un archivo").assertHasClickAction()
        assertEquals(0, drive.requestCount)
    }

    private fun dieUnderTheScreenOfGoogle(): Map<String, List<Any?>> {
        val process = AppProcess(savedState = emptyMap())
        showProcess(process)
        composeRule.onNodeWithText("Ya tengo una copia").performClick()
        composeRule.tapOnceDrawn(hasText(FROM_DRIVE))
        composeRule.waitUntilOpen(documentPicker)
        val savedState: Map<String, List<Any?>> = composeRule.runOnUiThread { process.leave() }
        end(process)
        return savedState
    }

    private fun end(process: AppProcess) {
        composeRule.runOnUiThread {
            composeRule.activity.setContent { }
            process.viewModelStore.clear()
        }
        composeRule.waitForIdle()
    }

    private fun landInTheBackgroundThenDie(): Map<String, List<Any?>> {
        val process = AppProcess(savedState = emptyMap())
        showProcess(process)
        pickACopy()
        val savedState: Map<String, List<Any?>> = composeRule.runOnUiThread { process.leave() }
        host.get<HeldCopy>().release()
        waitUntilLanded()
        end(process)
        return savedState
    }

    private fun pickACopy() {
        val document = HeldDocument(id = "msf:1", json = copyFile("snapshot-v6.json"))
        composeRule.onNodeWithText("Ya tengo una copia").performClick()
        composeRule.tapOnceDrawn(hasText("Desde un archivo"))
        composeRule.waitUntilOpen(documentPicker)
        composeRule.runOnUiThread { documentPicker.pick(document) }
        composeRule.finishReading(document)
        composeRule.waitUntil(HOST_WAIT_MILLIS) {
            composeRule.waitForIdle()
            host.get<HeldCopy>().isInTheApp
        }
    }

    private fun waitUntilLanded() {
        composeRule.waitUntil(HOST_WAIT_MILLIS) {
            composeRule.runOnUiThread { shadowOf(Looper.getMainLooper()).idle() }
            host.get<AppPreferences>().firstLaunchSeen
        }
        assertEquals(listOf("tx-1"), movements())
        composeRule.waitForIdle()
    }

    private fun assertOnTheMovements() {
        composeRule.waitForIdle()
        composeRule.onNodeWithText(FIRST_SPEND).assertDoesNotExist()
        composeRule.tab("Inicio").assertIsSelected()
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

    private class HeldCopy(private val reader: SnapshotFileReader) : SnapshotFileReader {

        private val released: CompletableDeferred<Unit> = CompletableDeferred()

        @Volatile
        var isInTheApp: Boolean = false
            private set

        override suspend fun read(text: String): SnapshotFile {
            isInTheApp = true
            released.await()
            return reader.read(text)
        }

        fun release() {
            released.complete(Unit)
        }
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
