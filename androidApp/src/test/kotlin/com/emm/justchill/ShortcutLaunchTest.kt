package com.emm.justchill

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Looper
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.emm.justchill.core.database.transaction.DefaultTransactionRepository
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.preferences.AppPreferences
import com.emm.justchill.core.shortcuts.ShortcutRelayActivity
import com.emm.justchill.shell.HOST_WAIT_MILLIS
import com.emm.justchill.shell.HeldAnswer
import com.emm.justchill.shell.HeldTransactionRepository
import com.emm.justchill.shell.openAjustes
import com.emm.justchill.shell.tab
import com.emm.justchill.shell.tapOnceDrawn
import com.emm.justchill.shell.waitUntilDrawn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.dsl.module
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class ShortcutLaunchTest {

    private var writeAnswer: HeldAnswer = HeldAnswer().apply { release() }

    @get:Rule(order = 0)
    val graph = InstalledGraphRule(
        overrides = module {
            factory<TransactionRepository> {
                HeldTransactionRepository(stored = DefaultTransactionRepository(get()), answer = writeAnswer)
            }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeTestRule = createEmptyComposeRule()

    @Test
    fun `Gasto opens a closed app on a pad that writes a spend`() {
        launchFrom(installedShortcut("spend")) { typeOf("Gasto").assertIsSelected() }
    }

    @Test
    fun `Ingreso opens a closed app on a pad that writes an income`() {
        launchFrom(installedShortcut("income")) { typeOf("Ingreso").assertIsSelected() }
    }

    @Test
    fun `Deudas opens a closed app on the debts`() {
        launchFrom(installedShortcut("loans")) {
            composeRule.tab("Deudas").assertIsSelected()
        }
    }

    @Test
    fun `a shortcut opens over the tab an open app was on`() {
        launchFromTheIcon { app ->
            composeRule.tab("Deudas").performClick()

            app.tap(installedShortcut("income"))
            typeOf("Ingreso").assertIsSelected()
            composeRule.onNodeWithContentDescription("Cerrar").performClick()

            composeRule.tab("Deudas").assertIsSelected()
        }
    }

    @Test
    fun `Gasto keeps the amount typed on the pad the bar opened`() {
        launchFromTheIcon { app ->
            composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
            typeFive()

            app.tap(installedShortcut("spend"))

            composeRule.onNodeWithContentDescription(FIVE_SOLES).assertIsDisplayed()
        }
    }

    @Test
    fun `Ingreso tapped twice keeps the amount typed after the first`() {
        launchFromTheIcon { app ->
            app.tap(installedShortcut("income"))
            typeFive()

            app.tap(installedShortcut("income"))

            composeRule.onNodeWithContentDescription(FIVE_SOLES).assertIsDisplayed()
        }
    }

    @Test
    fun `Ingreso over a pad that writes a spend opens one that writes an income`() {
        launchFromTheIcon { app ->
            composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
            typeOf("Gasto").assertIsSelected()

            app.tap(installedShortcut("income"))

            typeOf("Ingreso").assertIsSelected()
        }
    }

    @Test
    fun `Deudas leaves the amount typed on the pad behind it`() {
        launchFromTheIcon { app ->
            composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
            typeFive()

            app.tap(installedShortcut("loans"))
            composeRule.tab("Deudas").assertIsSelected()
            app.pressBack()

            composeRule.onNodeWithContentDescription(FIVE_SOLES).assertIsDisplayed()
        }
    }

    @Test
    fun `Ingreso keeps the amount typed on a pad that writes a spend`() {
        launchFromTheIcon { app ->
            composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
            typeFive()

            app.tap(installedShortcut("income"))

            typeOf("Ingreso").assertIsSelected()
            composeRule.onNodeWithContentDescription(FIVE_SOLES).assertIsDisplayed()
        }
    }

    @Test
    fun `Gasto turns back a pad turned to income by hand`() {
        launchFromTheIcon { app ->
            composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
            typeOf("Ingreso").performClick()

            app.tap(installedShortcut("spend"))

            typeOf("Gasto").assertIsSelected()
        }
    }

    @Test
    fun `Ingreso keeps what a pad brought back with Deshacer holds`() {
        createWhatThePadNeeds()
        launchFromTheIcon { app ->
            composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
            typeFive()
            composeRule.tapOnceDrawn(hasContentDescription("Guardar S/\u00A05.00 en Comida"))
            composeRule.tapOnceDrawn(hasText("Deshacer"))
            composeRule.waitUntilDrawn(hasText(ASKS_AGAIN))

            app.tap(installedShortcut("income"))

            composeRule.onNodeWithText(ASKS_AGAIN_FOR_AN_INCOME).assertIsDisplayed()
            composeRule.onNodeWithContentDescription(FIVE_SOLES).assertIsDisplayed()
        }
    }

    @Test
    fun `Ingreso leaves a new category half typed in sight and turns the pad under it`() {
        createWhatThePadNeeds()
        launchFromTheIcon { app ->
            composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
            typeFive()
            composeRule.tapOnceDrawn(hasContentDescription("Más categorías"))
            composeRule.onNodeWithContentDescription("Nueva categoría").performScrollTo().performClick()
            composeRule.onNodeWithText("ej. Comida").performTextInput("Zapatos")

            app.tap(installedShortcut("income"))
            composeRule.onNode(hasText("Zapatos") and hasSetTextAction()).assertIsDisplayed()
            composeRule.onNodeWithContentDescription("Volver").performClick()
            composeRule.tapOnceDrawn(hasText("Salir sin guardar") and hasClickAction())

            composeRule.waitUntilDrawn(hasContentDescription(FIVE_SOLES))
            typeOf("Ingreso").assertIsSelected()
        }
    }

    @Test
    fun `Deudas opens on the pad left over the debts`() {
        launchFromTheIcon { app ->
            app.tap(installedShortcut("loans"))
            app.tap(installedShortcut("spend"))
            typeFive()

            app.tap(installedShortcut("loans"))

            composeRule.onNodeWithContentDescription(FIVE_SOLES).assertIsDisplayed()
            composeRule.onNodeWithContentDescription("Cerrar").performClick()
            composeRule.tab("Deudas").assertIsSelected()
        }
    }

    @Test
    fun `Anotar on the debts comes back to the pad left over Inicio`() {
        launchFromTheIcon { app ->
            leaveFiveOverInicioForTheDebts(app)

            composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()

            composeRule.onNodeWithContentDescription(FIVE_SOLES).assertIsDisplayed()
            composeRule.onNodeWithContentDescription("Cerrar").performClick()
            composeRule.tab("Inicio").assertIsSelected()
        }
    }

    @Test
    fun `Gasto on the debts comes back to the pad left over Inicio`() {
        launchFromTheIcon { app ->
            leaveFiveOverInicioForTheDebts(app)

            app.tap(installedShortcut("spend"))

            composeRule.onNodeWithContentDescription(FIVE_SOLES).assertIsDisplayed()
        }
    }

    @Test
    fun `Ingreso on the debts turns the pad left over Inicio to an income`() {
        launchFromTheIcon { app ->
            leaveFiveOverInicioForTheDebts(app)

            app.tap(installedShortcut("income"))

            typeOf("Ingreso").assertIsSelected()
            composeRule.onNodeWithContentDescription(FIVE_SOLES).assertIsDisplayed()
        }
    }

    @Test
    fun `the pad left over the debts comes back after a recreation`() {
        launchFromTheIcon { app ->
            app.tap(installedShortcut("loans"))
            app.tap(installedShortcut("spend"))
            typeFive()

            app.recreate()
            composeRule.waitForIdle()

            composeRule.onNodeWithContentDescription(FIVE_SOLES).assertIsDisplayed()
            composeRule.onNodeWithContentDescription("Cerrar").performClick()
            composeRule.tab("Deudas").assertIsSelected()
        }
    }

    @Test
    fun `Ingreso pressed while a spend is being written leaves one movement`() {
        createWhatThePadNeeds()
        writeAnswer = HeldAnswer()
        launchFrom(installedShortcut("spend")) { app ->
            typeFive()
            composeRule.tapOnceDrawn(hasContentDescription("Guardar S/\u00A05.00 en Comida"))

            awaitTheWrite()
            app.tap(installedShortcut("income"))
            writeAnswer.release()
            composeRule.waitUntilDrawn(hasText(SAVED_FIVE))

            assertEquals(1L, storedMovements())
        }
    }

    @Test
    fun `Ingreso pressed while a spend is being written does not turn the next pad`() {
        createWhatThePadNeeds()
        writeAnswer = HeldAnswer()
        launchFrom(installedShortcut("spend")) { app ->
            typeFive()
            composeRule.tapOnceDrawn(hasContentDescription("Guardar S/\u00A05.00 en Comida"))
            awaitTheWrite()
            app.tap(installedShortcut("income"))
            writeAnswer.release()
            composeRule.waitUntilDrawn(hasText(SAVED_FIVE))

            composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()

            typeOf("Gasto").assertIsSelected()
            composeRule.onNodeWithContentDescription(FIVE_SOLES).assertDoesNotExist()
        }
    }

    @Test
    fun `Ingreso does not turn the next pad when the spend is saved before its pad reads the request`() {
        createWhatThePadNeeds()
        writeAnswer = HeldAnswer()
        launchFrom(installedShortcut("spend")) { app ->
            typeFive()
            composeRule.tapOnceDrawn(hasContentDescription("Guardar S/\u00A05.00 en Comida"))
            awaitTheWrite()
            composeRule.mainClock.autoAdvance = false

            app.tap(installedShortcut("income"))
            composeRule.mainClock.advanceTimeByFrame()
            writeAnswer.release()
            shadowOf(Looper.getMainLooper()).idle()
            composeRule.mainClock.autoAdvance = true
            composeRule.waitForIdle()
            composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()

            typeOf("Gasto").assertIsSelected()
            assertEquals(1L, storedMovements())
        }
    }

    @Test
    fun `Ingreso finds an empty pad when the spend was saved under the debts`() {
        createWhatThePadNeeds()
        writeAnswer = HeldAnswer()
        launchFrom(installedShortcut("spend")) { app ->
            typeFive()
            composeRule.tapOnceDrawn(hasContentDescription("Guardar S/\u00A05.00 en Comida"))
            awaitTheWrite()
            app.tap(installedShortcut("loans"))
            composeRule.tab("Deudas").assertIsSelected()
            writeAnswer.release()
            shadowOf(Looper.getMainLooper()).idle()
            composeRule.waitForIdle()

            app.tap(installedShortcut("income"))

            typeOf("Ingreso").assertIsSelected()
            composeRule.onNodeWithContentDescription(FIVE_SOLES).assertDoesNotExist()
            assertEquals(1L, storedMovements())
        }
    }

    @Test
    fun `a shortcut that opened no pad leaves the next one on Gasto`() {
        launchFromTheIcon { app ->
            app.pause()
            app.newIntent(relayed(installedShortcut("income")))
            composeRule.waitForIdle()
            app.resume()

            composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()

            typeOf("Gasto").assertIsSelected()
        }
    }

    @Test
    fun `a shortcut that opened no pad on a cold start leaves the next one on Gasto`() {
        val income: Intent = relayed(installedShortcut("income"))
        Robolectric.buildActivity(MainActivity::class.java, income).use { app ->
            app.create().start().postCreate(null).visible()
            composeRule.waitForIdle()
            app.resume()

            composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()

            typeOf("Gasto").assertIsSelected()
        }
    }

    @Test
    fun `Gasto pressed again while its pad is closing opens an empty one`() {
        createWhatThePadNeeds()
        launchFrom(installedShortcut("spend")) { app ->
            typeFive()
            composeRule.waitUntilDrawn(hasContentDescription("Guardar S/\u00A05.00 en Comida"))
            composeRule.mainClock.autoAdvance = false
            composeRule.onNodeWithContentDescription("Guardar S/\u00A05.00 en Comida").performClick()
            composeRule.waitUntil(HOST_WAIT_MILLIS) {
                composeRule.mainClock.advanceTimeByFrame()
                composeRule.onAllNodes(hasContentDescription("Anotar movimiento")).fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithContentDescription("Cerrar").assertExists()

            app.tap(installedShortcut("spend"))
            composeRule.mainClock.autoAdvance = true
            composeRule.waitForIdle()

            typeOf("Gasto").assertIsSelected()
            composeRule.onNodeWithContentDescription(FIVE_SOLES).assertDoesNotExist()
        }
    }

    @Test
    fun `a shortcut pressed before the welcome page is read opens no pad`() {
        graph.host.get<AppPreferences>().firstLaunchSeen = false

        launchFrom(installedShortcut("income")) {
            composeRule.onNodeWithText("Anotar mi primer gasto").assertIsDisplayed()
            composeRule.onNodeWithContentDescription("Cerrar").assertDoesNotExist()
        }
    }

    @Test
    fun `a shortcut opens the pad over a page with a sheet open`() {
        launchFromTheIcon { app ->
            composeRule.openAjustes()
            composeRule.onNode(hasText("Tema") and hasClickAction()).performScrollTo().performClick()
            composeRule.onNode(hasText("Claro") and hasClickAction()).assertIsDisplayed()

            app.tap(installedShortcut("income"))

            typeOf("Ingreso").assertIsSelected()
            composeRule.onNode(hasText("Claro") and hasClickAction()).assertDoesNotExist()
        }
    }

    @Test
    fun `a rotation does not open the pad again`() {
        launchFrom(installedShortcut("income")) { app ->
            composeRule.onNodeWithContentDescription("Cerrar").performClick()
            composeRule.tab("Inicio").assertIsSelected()

            app.recreate()
            composeRule.waitForIdle()

            composeRule.tab("Inicio").assertIsSelected()
        }
    }

    @Test
    fun `a pinned combo tapped before it is retired opens the pad`() {
        val pinnedCombo: Intent = Intent("com.emm.justchill.action.ADD_TRANSACTION")
            .setClass(RuntimeEnvironment.getApplication(), MainActivity::class.java)
            .putExtra("com.emm.justchill.extra.ACCOUNT_ID", "deleted-account")
            .putExtra("com.emm.justchill.extra.CATEGORY_ID", "deleted-category")
            .putExtra("com.emm.justchill.extra.TYPE", "Spend")

        launch(pinnedCombo) { typeOf("Gasto").assertIsSelected() }
    }

    @Test
    fun `what a shortcut opens first leaves no trace in the recent apps`() {
        val application: Application = RuntimeEnvironment.getApplication()

        val relay: ActivityInfo = application.packageManager.getActivityInfo(
            ComponentName(application, ShortcutRelayActivity::class.java),
            0,
        )

        assertTrue(relay.flags and ActivityInfo.FLAG_EXCLUDE_FROM_RECENTS != 0)
    }

    @Test
    fun `what a shortcut opens first is not in the task Android clears`() {
        val application: Application = RuntimeEnvironment.getApplication()
        val packages: PackageManager = application.packageManager
        val app: ActivityInfo = packages.getActivityInfo(ComponentName(application, MainActivity::class.java), 0)
        val relay: ActivityInfo =
            packages.getActivityInfo(ComponentName(application, ShortcutRelayActivity::class.java), 0)

        assertEquals(application.packageName, app.taskAffinity)
        assertTrue(relay.taskAffinity.isNullOrEmpty(), "${relay.taskAffinity}")
    }

    @Test
    fun `a relayed shortcut reaches the app that is open and closes what is over it`() {
        val flags: Int = relayed(installedShortcut("spend")).flags

        assertEquals(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP, flags)
    }

    private fun relayed(shortcut: LauncherShortcut): Intent {
        assertEquals(ShortcutRelayActivity::class.java.name, shortcut.intent.component?.className)
        return Robolectric.buildActivity(ShortcutRelayActivity::class.java, shortcut.intent).create().use { relay ->
            assertTrue(relay.get().isFinishing)
            val next: Intent = checkNotNull(shadowOf(relay.get()).nextStartedActivity) { "The relay opened nothing" }
            assertEquals(MainActivity::class.java.name, next.component?.className)
            next
        }
    }

    private fun launchFromTheIcon(check: (ActivityController<MainActivity>) -> Unit) {
        launch(
            Intent(Intent.ACTION_MAIN).setClass(RuntimeEnvironment.getApplication(), MainActivity::class.java),
            check,
        )
    }

    private fun launchFrom(shortcut: LauncherShortcut, check: (ActivityController<MainActivity>) -> Unit) {
        launch(relayed(shortcut), check)
    }

    private fun launch(intent: Intent, check: (ActivityController<MainActivity>) -> Unit) {
        Robolectric.buildActivity(MainActivity::class.java, intent).setup().use { app ->
            composeRule.waitForIdle()
            check(app)
        }
    }

    private fun ActivityController<MainActivity>.tap(shortcut: LauncherShortcut) {
        pause()
        newIntent(relayed(shortcut))
        resume()
        composeRule.waitForIdle()
    }

    private fun leaveFiveOverInicioForTheDebts(app: ActivityController<MainActivity>) {
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
        typeFive()
        app.tap(installedShortcut("loans"))
        composeRule.tab("Deudas").assertIsSelected()
    }

    private fun ActivityController<MainActivity>.pressBack() {
        composeRule.runOnUiThread { get().onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    private fun createWhatThePadNeeds(): Unit = runBlocking {
        graph.host.get<AccountRepository>().create(AccountUpsert(AccountId("yape"), "Yape", AccountType.Wallet))
        graph.host.get<CategoryRepository>().create(
            CategoryUpsert(CategoryId("food"), "Comida", "food", "orange", CategoryType.Spend),
        )
    }

    private fun storedMovements(): Long = runBlocking {
        graph.host.get<TransactionRepository>().observeTotals().first().movementCount
    }

    private fun awaitTheWrite() {
        composeRule.waitUntil(HOST_WAIT_MILLIS) {
            shadowOf(Looper.getMainLooper()).idle()
            writeAnswer.isAwaited
        }
    }

    private fun typeFive() {
        composeRule.onNodeWithContentDescription("5").performClick()
        composeRule.onNodeWithContentDescription(FIVE_SOLES).assertIsDisplayed()
    }

    private fun typeOf(label: String): SemanticsNodeInteraction =
        composeRule.onNode((hasText(label) or hasContentDescription(label)) and isSelectable())

    private companion object {
        const val ASKS_AGAIN: String = "Ya no está guardado. ¿En qué fue?"
        const val ASKS_AGAIN_FOR_AN_INCOME: String = "Ya no está guardado. ¿De dónde vino?"
        const val SAVED_FIVE: String = "Guardaste S/\u00A05.00 en Comida"
        const val FIVE_SOLES: String = "S/\u00A05"
    }
}
