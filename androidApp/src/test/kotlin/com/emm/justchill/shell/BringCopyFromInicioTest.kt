package com.emm.justchill.shell

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.database.category.DefaultCategoryRepository
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.RecoveringRead
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals

private const val EMPTY: String = "Todavía no anotas nada"
private const val LANDED: String = "Volvió tu copia del 12 de agosto de 2025, con 1 movimiento y 2 deudas"
private const val UNREADABLE: String = "No pudimos leer tu data"
private const val ATTEMPTS_OF_A_READ: Int = 4

@RunWith(RobolectricTestRunner::class)
class BringCopyFromInicioTest {

    private val documentPicker = DocumentPicker()
    private var availability = FakeBackupAvailability(isAvailable = false)
    private val categories: RecoveringRead<List<Category>> = RecoveringRead<List<Category>>(emptyList())
        .apply { isReadable = true }

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            factory<BackupAvailability> { availability }
            factory<CategoryRepository> { RecoveringCategoryRepository(DefaultCategoryRepository(get()), categories) }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `the button of an empty Inicio opens the files`() {
        openApp()

        composeRule.waitUntilDrawn(hasText(EMPTY))
        composeRule.openTheImportPicker()

        composeRule.waitUntilOpen(documentPicker)
        composeRule.tab("Inicio").assertIsSelected()
    }

    @Test
    fun `where an account can hold copies the button opens both origins`() {
        availability = FakeBackupAvailability(isAvailable = true)
        openApp()

        composeRule.waitUntilDrawn(hasText(EMPTY))
        composeRule.openTheImportPicker()

        composeRule.waitUntilDrawn(hasText("Desde tu cuenta"))
    }

    @Test
    fun `the button is busy while the copy is brought`() {
        val document = HeldDocument(id = "msf:1", json = copyFile("snapshot-v6.json"))
        openApp()

        bring(document)

        composeRule.onNodeWithText("Traer una copia").assertIsNotEnabled()
        composeRule.finishReading(document)
    }

    @Test
    fun `the copy that lands on an empty Inicio is told over its movements`() {
        val document = HeldDocument(id = "msf:1", json = copyFile("snapshot-v6.json"))
        openApp()

        bring(document)
        composeRule.finishReading(document)
        composeRule.tapOnceDrawn(hasText("Reemplazar todo"))

        composeRule.waitUntilDrawn(hasText(LANDED))
        composeRule.waitUntilGone(hasText(EMPTY), from = isTab("Inicio"))
    }

    @Test
    fun `a copy that lands over a paused Inicio is told on the way back`() {
        val pausable = PausableHost().apply { resume() }
        val document = HeldDocument(id = "msf:1", json = copyFile("snapshot-v6.json"))
        composeRule.setContent { documentPicker.Provide { pausable.Content(host.app) } }
        bring(document)
        composeRule.finishReading(document)
        composeRule.waitUntilDrawn(hasText("Reemplazar todo"))
        composeRule.runOnUiThread { pausable.pause() }
        composeRule.onNodeWithText("Reemplazar todo").performClick()
        composeRule.waitUntilGone(hasText(EMPTY), from = isTab("Inicio"))
        composeRule.waitForIdle()

        composeRule.runOnUiThread { pausable.resume() }

        composeRule.waitUntilDrawn(hasText(LANDED))
    }

    @Test
    fun `an empty Inicio does not say that the categories were not read`() {
        categories.isReadable = false
        openApp()
        composeRule.waitUntilDrawn(hasText(EMPTY))

        composeRule.waitUntil(HOST_WAIT_MILLIS) {
            composeRule.waitForIdle()
            categories.attempts == ATTEMPTS_OF_A_READ
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(UNREADABLE).assertDoesNotExist()
    }

    @Test
    fun `an Inicio with movements reads nothing for a copy`() {
        host.saveASpend()
        openApp()

        composeRule.waitUntilDrawn(hasText("Gastaste", substring = true))
        composeRule.waitForIdle()

        assertEquals(0, categories.attempts)
    }

    private fun bring(document: HeldDocument) {
        composeRule.waitUntilDrawn(hasText(EMPTY))
        composeRule.openTheImportPicker()
        composeRule.waitUntilOpen(documentPicker)
        composeRule.runOnUiThread { documentPicker.pick(document) }
        composeRule.waitForIdle()
    }

    private fun openApp() {
        composeRule.setContent { KoinIsolatedContext(host.app) { documentPicker.Provide { AppNavHost() } } }
    }
}
