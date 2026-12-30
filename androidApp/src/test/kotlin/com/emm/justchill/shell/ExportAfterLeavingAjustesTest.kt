package com.emm.justchill.shell

import android.net.Uri
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import java.io.FileNotFoundException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.Test

private const val WAIT_SECONDS: Long = 10L

@RunWith(RobolectricTestRunner::class)
class ExportAfterLeavingAjustesTest {

    @get:Rule(order = 0)
    val host = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val documentPicker = DocumentPicker()
    private val target: Uri = Uri.parse("content://cloud/copy")

    @Test
    fun `a copy cut halfway after leaving Ajustes is told on Inicio`() {
        documentPicker.files.hold(target, text = "")
        val write = HeldWrite(documentPicker.files.truncated(target))
        documentPicker.openForWriting(target) { write }
        exportOverTheTarget()
        write.awaitHalf()
        goBackToInicio()

        write.breakIt()

        composeRule.waitUntilDrawn(hasText("El archivo quedó incompleto y no sirve como copia. Guárdala otra vez."))
    }

    @Test
    fun `a copy whose file never opened after leaving Ajustes is told on Inicio`() {
        documentPicker.files.hold(target, text = "")
        val opening = CountDownLatch(1)
        documentPicker.openForWriting(target) {
            check(opening.await(WAIT_SECONDS, TimeUnit.SECONDS)) { "The test never let the file open" }
            throw FileNotFoundException("The provider is offline")
        }
        exportOverTheTarget()
        goBackToInicio()

        opening.countDown()

        composeRule.waitUntilDrawn(hasText("No pudimos guardar tu copia. Prueba otra vez."))
    }

    @Test
    fun `no copy is brought from Ajustes until the one it saves is written`() {
        documentPicker.files.hold(target, text = "")
        val write = HeldWrite(documentPicker.files.truncated(target))
        documentPicker.openForWriting(target) { write }
        exportOverTheTarget()
        write.awaitHalf()

        composeRule.onNodeWithText("Traer una copia").assertExists()
        composeRule.onNode(control("Traer una copia")).assertDoesNotExist()

        write.breakIt()
        composeRule.waitUntilDrawn(control("Traer una copia"))
    }

    private fun exportOverTheTarget() {
        composeRule.setContent {
            KoinIsolatedContext(host.app) { documentPicker.Provide { AppNavHost() } }
        }
        composeRule.openAjustes()
        composeRule.askForAFullBackup()
        composeRule.waitUntilOpen(documentPicker)
        composeRule.runOnUiThread { documentPicker.saveOver(target) }
        composeRule.waitForIdle()
    }

    private fun goBackToInicio() {
        composeRule.onNodeWithContentDescription("Volver").performClick()
        composeRule.tab("Inicio").assertIsSelected()
    }
}
