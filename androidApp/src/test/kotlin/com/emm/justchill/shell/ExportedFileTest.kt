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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

private const val EXPORT_FAILED: String = "No pude exportar tu data. Inténtalo de nuevo."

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
