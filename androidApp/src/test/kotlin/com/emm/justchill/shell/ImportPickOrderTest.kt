package com.emm.justchill.shell

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.emm.justchill.core.ui.navigation.PickedFile
import com.emm.justchill.core.ui.navigation.PlatformHostActions
import com.emm.justchill.core.ui.navigation.ResultSlot
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private const val OLD_JSON: String = """{"from":"old"}"""
private const val NEW_JSON: String = """{"from":"new"}"""

@RunWith(RobolectricTestRunner::class)
class ImportPickOrderTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val documentPicker = DocumentPicker()
    private val pickedFile: ResultSlot<PickedFile> = ResultSlot(mutableStateOf(null))
    private val messages: MutableList<String> = mutableListOf()
    private lateinit var platform: PlatformHostActions

    @Test
    fun `a slow read that ends after a newer one does not replace it`() {
        val old = HeldDocument(id = "old", json = OLD_JSON)
        val new = HeldDocument(id = "new", json = NEW_JSON)
        startReading(old)
        startReading(new)

        finishRead(new)
        finishRead(old)

        assertEquals(NEW_JSON, offeredText())
    }

    @Test
    fun `a file that fails to read after a newer pick is not refused`() {
        val old = HeldDocument(id = "old", json = null)
        val new = HeldDocument(id = "new", json = NEW_JSON)
        startReading(old)
        startReading(new)

        finishRead(old)
        finishRead(new)

        assertEquals(emptyList(), messages)
        assertEquals(NEW_JSON, offeredText())
    }

    @Test
    fun `a new pick withdraws the older file while the new one is still being read`() {
        val old = HeldDocument(id = "old", json = OLD_JSON)
        val new = HeldDocument(id = "new", json = null)
        startReading(old)
        finishRead(old)
        val offeredFirst: String? = offeredText()

        startReading(new)
        val offeredMeanwhile: PickedFile? = pickedFile.pending
        finishRead(new)

        assertEquals(OLD_JSON, offeredFirst)
        assertEquals(listOf(PickedFile.BeingRead, PickedFile.Unreadable), listOf(offeredMeanwhile, pickedFile.pending))
    }

    @Test
    fun `a read that ends in the same frame as a newer pick is not offered`() {
        val old = HeldDocument(id = "old", json = OLD_JSON)
        val new = HeldDocument(id = "new", json = NEW_JSON)
        startReading(old)
        openThePicker()

        composeRule.runOnUiThread {
            old.releaseAndAwaitItsThread()
            documentPicker.pick(new)
        }
        composeRule.waitForIdle()
        val offeredMeanwhile: String? = offeredText()
        finishRead(new)

        assertEquals(listOf(null, NEW_JSON), listOf(offeredMeanwhile, offeredText()))
    }

    @Test
    fun `a cancelled picker offers nothing and says nothing`() {
        openThePicker()
        cancelThePicker()

        assertNull(pickedFile.pending)
        assertEquals(emptyList(), messages)
    }

    @Test
    fun `a second pick that is cancelled leaves the first one being read`() {
        val first = HeldDocument(id = "first", json = OLD_JSON)
        startReading(first)

        openThePicker()
        cancelThePicker()
        finishRead(first)

        assertEquals(OLD_JSON, offeredText())
        assertEquals(emptyList(), messages)
    }

    @Test
    fun `a second pick that is cancelled leaves the first one waiting for its answer`() {
        val first = HeldDocument(id = "first", json = OLD_JSON)
        startReading(first)
        finishRead(first)

        openThePicker()
        cancelThePicker()

        assertEquals(OLD_JSON, offeredText())
        assertEquals(emptyList(), messages)
    }

    @Test
    fun `the same file picked twice is offered as the second read found it`() {
        val before = HeldDocument(id = "same", json = OLD_JSON)
        val after = HeldDocument(id = "same", json = NEW_JSON)
        startReading(before)
        startReading(after)

        finishRead(after)
        finishRead(before)

        assertEquals(NEW_JSON, offeredText())
    }

    private fun offeredText(): String? = (pickedFile.pending as? PickedFile.Text)?.content

    private fun startReading(document: HeldDocument) {
        openThePicker()
        composeRule.runOnUiThread { documentPicker.pick(document) }
        composeRule.waitForIdle()
        document.awaitReadStart()
    }

    private fun finishRead(document: HeldDocument) {
        document.releaseAndAwaitItsThread()
        composeRule.waitForIdle()
    }

    private fun cancelThePicker() {
        composeRule.runOnUiThread { documentPicker.cancel() }
        composeRule.waitForIdle()
    }

    private fun openThePicker() {
        if (!::platform.isInitialized) showTheHost()
        composeRule.runOnUiThread { platform.requestImport {} }
    }

    private fun showTheHost() {
        composeRule.setContent {
            documentPicker.Provide {
                platform = rememberPlatformHostActions(
                    showMessage = { text, _ -> messages += text },
                    pickedFile = pickedFile,
                    io = ThreadPerTaskDispatcher,
                )
            }
        }
        composeRule.waitForIdle()
    }
}
