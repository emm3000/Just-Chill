package com.emm.justchill.shell

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.testing.FakeBackupAvailability
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h1600dp")
class SheetWhileThePhoneIsPausedTest {

    private val phone: PausableHost = PausableHost()
    private val documentPicker: DocumentPicker = DocumentPicker()

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(
        overrides = module { factory<BackupAvailability> { FakeBackupAvailability(isAvailable = false) } },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Before
    fun openTheApp() {
        host.saveASpend()
        composeRule.runOnUiThread(phone::resume)
        composeRule.setContent { documentPicker.Provide { phone.Content(host.app) } }
    }

    @Test
    fun `the themes closed while the phone is paused stay closed`() {
        composeRule.openAjustes()

        assertItStaysClosed("Tema")
    }

    @Test
    fun `the files to save closed while the phone is paused stay closed`() {
        composeRule.openAjustes()

        assertItStaysClosed("Guardar en un archivo")
    }

    @Test
    fun `the months of Inicio closed while the phone is paused stay closed`() {
        assertItStaysClosed("Agosto")
    }

    @Test
    fun `the months of Reporte closed while the phone is paused stay closed`() {
        composeRule.tab("Resumen").performClick()

        assertItStaysClosed("Agosto")
    }

    @Test
    fun `the days of a movement closed while the phone is paused stay closed`() {
        composeRule.openFromInicio("Menú")

        assertItStaysClosed("Cuándo")
    }

    @Test
    fun `a file refused while the phone is paused is told on the way back`() {
        val document = HeldDocument(id = "msf:1", json = "")
        composeRule.openAjustes()
        composeRule.openTheCopyPageFromAjustes()
        composeRule.openTheImportPicker()
        composeRule.runOnUiThread { documentPicker.pick(document) }
        composeRule.runOnUiThread(phone::pause)
        composeRule.finishReading(document)
        composeRule.waitForIdle()

        composeRule.runOnUiThread(phone::resume)

        composeRule.waitUntilDrawn(hasText("Ese archivo está vacío"))
    }

    private fun assertItStaysClosed(opener: String) {
        val row: SemanticsMatcher = hasText(opener, substring = true) and hasClickAction()
        composeRule.waitUntilDrawn(row)
        composeRule.waitForIdle()
        composeRule.onNode(row).performClick()
        composeRule.waitUntil { composeRule.onAllNodes(isRoot()).fetchSemanticsNodes().size == 2 }
        composeRule.waitForIdle()

        composeRule.runOnUiThread(phone::pause)
        composeRule.onAllNodes(isRoot()).onLast().performTouchInput { click(Offset(x = centerX, y = 1f)) }
        composeRule.waitForIdle()
        composeRule.runOnUiThread(phone::resume)
        composeRule.waitForIdle()

        composeRule.onAllNodes(isRoot()).assertCountEquals(1)
    }
}
