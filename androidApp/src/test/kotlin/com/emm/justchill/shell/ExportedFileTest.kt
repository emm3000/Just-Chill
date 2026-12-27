package com.emm.justchill.shell

import android.net.Uri
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.emm.justchill.core.backup.decodeBackupPayloadOrNull
import com.emm.justchill.core.ui.navigation.PickedBackup
import com.emm.justchill.core.ui.navigation.PlatformHostActions
import com.emm.justchill.core.ui.navigation.ResultSlot
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.FileNotFoundException
import java.io.FilterOutputStream
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

private const val EXPORT_FAILED: String = "No pude exportar tu data. Inténtalo de nuevo."
private const val EXPORT_INCOMPLETE: String = "El archivo quedó incompleto: no es un respaldo. Exporta de nuevo."

@RunWith(RobolectricTestRunner::class)
class ExportedFileTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val restoration = StateRestorationTester(composeRule)
    private val documentPicker = DocumentPicker()
    private val pickedBackup: ResultSlot<PickedBackup> = ResultSlot(mutableStateOf(null))
    private val target: Uri = Uri.parse("content://cloud/yesterday")
    private val saved: MutableList<Boolean> = mutableListOf()
    private val messages: MutableList<String> = mutableListOf()
    private val backup: String =
        checkNotNull(javaClass.getResource("/backup/snapshot-v4-trunk.json")).readText()
    private lateinit var platform: PlatformHostActions

    @Test
    fun `an export over a longer file leaves a backup that can be read`() {
        documentPicker.files.hold(target, text = backup + backup)
        askForAnExport()

        composeRule.runOnUiThread { documentPicker.saveOver(target) }
        composeRule.waitUntil { saved.isNotEmpty() }

        assertEquals(listOf(true), saved)
        assertNotNull(decodeBackupPayloadOrNull(checkNotNull(documentPicker.files.textOf(target))))
        assertEquals(backup, documentPicker.files.textOf(target))
    }

    @Test
    fun `an export lost with the process leaves the file it was aimed at as it was`() {
        documentPicker.files.hold(target, text = backup)
        askForAnExport()

        restoration.emulateSavedInstanceStateRestore()
        composeRule.runOnUiThread { documentPicker.saveOver(target) }
        composeRule.waitUntil { messages.isNotEmpty() }

        assertEquals(listOf(EXPORT_FAILED), messages)
        assertEquals(backup, documentPicker.files.textOf(target))
    }

    @Test
    fun `an export cut halfway says the file is not a backup`() {
        documentPicker.files.hold(target, text = backup)
        val write = HeldWrite(documentPicker.files.truncated(target))
        documentPicker.openForWriting(target) { write }
        askForAnExport()

        composeRule.runOnUiThread { documentPicker.saveOver(target) }
        composeRule.waitForIdle()
        write.awaitHalf()
        val saidMeanwhile: List<String> = messages.toList()
        write.breakIt()
        waitForTheOutcome()

        assertNull(decodeBackupPayloadOrNull(checkNotNull(documentPicker.files.textOf(target))))
        assertEquals(listOf(emptyList(), listOf(EXPORT_INCOMPLETE)), listOf(saidMeanwhile, messages))
        assertEquals(emptyList(), saved)
    }

    @Test
    fun `an export whose file cannot be closed is not a saved one`() {
        documentPicker.files.hold(target, text = backup)
        documentPicker.openForWriting(target) {
            object : FilterOutputStream(documentPicker.files.truncated(target)) {
                override fun close() {
                    super.close()
                    throw IOException("The provider refused the file")
                }
            }
        }
        askForAnExport()

        composeRule.runOnUiThread { documentPicker.saveOver(target) }
        waitForTheOutcome()

        assertEquals(listOf(EXPORT_INCOMPLETE), messages)
        assertEquals(emptyList(), saved)
    }

    @Test
    fun `an export whose file never opened is not called incomplete`() {
        documentPicker.files.hold(target, text = backup)
        documentPicker.openForWriting(target) { throw FileNotFoundException("The provider is offline") }
        askForAnExport()

        composeRule.runOnUiThread { documentPicker.saveOver(target) }
        waitForTheOutcome()

        assertEquals(listOf(false), saved)
        assertEquals(emptyList(), messages)
    }

    private fun waitForTheOutcome() {
        composeRule.waitUntil { saved.isNotEmpty() || messages.isNotEmpty() }
    }

    private fun askForAnExport() {
        restoration.setContent {
            documentPicker.Provide {
                platform = rememberPlatformHostActions(
                    showMessage = { text, _ -> messages += text },
                    showReadError = messages::add,
                    withdrawReadError = {},
                    pickedBackup = pickedBackup,
                    io = ThreadPerTaskDispatcher,
                )
            }
        }
        composeRule.runOnIdle { platform.requestExport("backup.json", backup) { isSaved -> saved += isSaved } }
        composeRule.waitForIdle()
    }
}
