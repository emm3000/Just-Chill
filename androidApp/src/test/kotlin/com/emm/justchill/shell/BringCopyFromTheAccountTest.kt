package com.emm.justchill.shell

import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.emm.justchill.core.backup.BackupOrchestrator
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import com.emm.justchill.core.domain.shared.backup.cloud.CloudSnapshots
import com.emm.justchill.core.preferences.AppPreferences
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeCloudSnapshots
import com.emm.justchill.core.testing.cloudSnapshotTakenAt
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val COPIES_FOUND: String = "Tu cuenta ya tiene copias"
private const val CONSENT: String = "Tu copia va a llevar todo"
private const val QUESTION: String = "¿Reemplazar todo lo de este teléfono?"
private const val CUT_FILE: String =
    "El archivo quedó incompleto y no sirve como copia. Lo de este teléfono no cambió."
private const val LANDED: String = "Volvió tu copia del 14 de agosto, con 1 movimiento"

@RunWith(RobolectricTestRunner::class)
class BringCopyFromTheAccountTest {

    private val documentPicker = DocumentPicker()
    private val repository = HeldSignInRepository()
    private val snapshots =
        FakeCloudSnapshots(listOf(cloudSnapshotTakenAt(LocalDateTime(2026, Month.AUGUST, 14, 21, 40))))

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            factory<AuthRepository> { repository }
            factory<BackupAvailability> { FakeBackupAvailability(isAvailable = true) }
            factory<CloudSnapshots> { snapshots }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Before
    fun fillThePhoneAndTheCopy() {
        host.saveASpend()
        val phone: LocalSnapshot = ledger()
        snapshots.content = phone.copy(
            transactions = phone.transactions.map { it.copy(transactionId = TransactionId("of-the-copy")) },
        )
    }

    @Test
    fun `signing in to an account with copies opens the list before the consent`() {
        openApp()

        signInFromAjustes()

        composeRule.waitUntilDrawn(hasText(COPIES_FOUND))
        composeRule.onNodeWithText(CONSENT).assertDoesNotExist()
    }

    @Test
    fun `keeping the phone goes on to the consent`() {
        openApp()
        signInFromAjustes()

        composeRule.tapOnceDrawn(hasText("Seguir con lo de este teléfono"))

        composeRule.waitUntilDrawn(hasText(CONSENT))
        composeRule.onNodeWithText("Ahora no").performClick()
        composeRule.waitUntilDrawn(hasText("Traer una copia"))
        composeRule.onNode(hasText("Revisar") and hasClickAction()).performScrollTo().assertIsDisplayed()
        assertEquals(listOf("menu"), movements())
    }

    @Test
    fun `copies found after the consent are told in Ajustes, where the button opens the list`() {
        repository.answerSignIn()
        runBlocking { repository.signIn("ana@example.com", "clave-segura-1") }
        host.get<BackupMetadataStore>().setDestinationDisclosed("ana", epochMillis = 1L)
        val orchestrator: BackupOrchestrator = host.get()
        orchestrator.start()
        composeRule.waitUntil(HOST_WAIT_MILLIS) { orchestrator.health.value.canUploadToDestination }
        orchestrator.requestBackup(manual = true)
        openApp()

        composeRule.openAjustes()
        composeRule.waitUntilDrawn(hasText(COPIES_FOUND))
        composeRule.onNode(hasText("Elegir") and hasClickAction()).performScrollTo().performClick()

        composeRule.waitUntilDrawn(hasText("Seguir con lo de este teléfono"))
        composeRule.onNodeWithText("Ayer").assertIsDisplayed()
    }

    @Test
    fun `the copy that was chosen lands on Inicio`() {
        openApp()
        signInFromAjustes()

        composeRule.tapOnceDrawn(hasText("Ayer") and hasClickAction())
        composeRule.waitUntilDrawn(hasText(QUESTION))
        composeRule.onNodeWithText("Reemplazar todo").performClick()

        composeRule.waitUntilDrawn(hasText(LANDED))
        composeRule.tab("Inicio").assertIsSelected()
        assertEquals(listOf("of-the-copy"), movements())
    }

    @Test
    fun `a file cut halfway after leaving the copies is told in Ajustes`() {
        val write: HeldWrite = savePhoneFirstHeldHalfway()
        composeRule.onNodeWithText("Cancelar").performClick()
        composeRule.onNodeWithContentDescription("Volver").performClick()
        composeRule.waitUntilDrawn(hasText("Copia en la nube"))
        composeRule.onNodeWithText("Ayer").assertDoesNotExist()

        write.breakIt()

        composeRule.waitUntilDrawn(hasText(CUT_FILE))
    }

    @Test
    fun `a file cut halfway under the open question is told only in it`() {
        val write: HeldWrite = savePhoneFirstHeldHalfway()

        write.breakIt()

        composeRule.waitUntilDrawn(hasText(CUT_FILE) and hasAnyAncestor(isDialog()))
        composeRule.waitForIdle()
        composeRule.onNode(hasText(CUT_FILE) and !hasAnyAncestor(isDialog())).assertDoesNotExist()
    }

    @Test
    fun `without a session the list sends to sign in then shows the copies`() {
        openApp()
        composeRule.openAjustes()
        composeRule.onNodeWithText("Traer una copia").performScrollTo().performClick()
        composeRule.tapOnceDrawn(hasText("Desde tu cuenta"))
        composeRule.waitUntilDrawn(hasText("Entra para ver tus copias"))

        composeRule.onNode(hasText("Entrar") and hasClickAction()).performClick()
        signIn()

        composeRule.waitUntilDrawn(hasText("Ayer"))
        composeRule.onNodeWithText("Elige una copia").assertIsDisplayed()
    }

    @Test
    fun `the welcome page offers both origins`() {
        host.get<AppPreferences>().firstLaunchSeen = false
        openApp()

        composeRule.onNodeWithText("Ya tengo una copia").performClick()

        composeRule.waitUntilDrawn(hasText("Desde tu cuenta"))
        composeRule.onNodeWithText("Desde un archivo").performClick()
        composeRule.waitForIdle()
        assertTrue(documentPicker.isOpen)
        composeRule.runOnUiThread { documentPicker.cancel() }
        composeRule.onNodeWithContentDescription("Volver").performClick()
        composeRule.onNodeWithText("Ya tengo una copia").assertIsDisplayed()
    }

    @Test
    fun `a file brought from the page of origins lands on Inicio`() {
        host.get<AppPreferences>().firstLaunchSeen = false
        openApp()
        composeRule.onNodeWithText("Ya tengo una copia").performClick()
        composeRule.tapOnceDrawn(hasText("Desde un archivo"))
        val document = HeldDocument(id = "msf:1", json = copyFile("snapshot-v6.json"))
        composeRule.waitUntilOpen(documentPicker)

        composeRule.runOnUiThread { documentPicker.pick(document) }
        composeRule.finishReading(document)
        composeRule.tapOnceDrawn(hasText("Reemplazar todo"))

        composeRule.waitUntilDrawn(hasText("Volvió tu copia", substring = true))
        composeRule.tab("Inicio").assertIsSelected()
        assertTrue(host.get<AppPreferences>().firstLaunchSeen)
    }

    private fun savePhoneFirstHeldHalfway(): HeldWrite {
        val target: Uri = Uri.parse("content://cloud/copy")
        documentPicker.files.hold(target, text = "")
        val write = HeldWrite(documentPicker.files.truncated(target))
        documentPicker.openForWriting(target) { write }
        openApp()
        signInFromAjustes()
        composeRule.tapOnceDrawn(hasText("Ayer") and hasClickAction())
        composeRule.tapOnceDrawn(hasText("Guardar antes en un archivo") and hasClickAction())
        composeRule.waitUntilOpen(documentPicker)
        composeRule.runOnUiThread { documentPicker.saveOver(target) }
        composeRule.waitForIdle()
        write.awaitHalf()
        return write
    }

    private fun openApp() {
        composeRule.setContent { KoinIsolatedContext(host.app) { documentPicker.Provide { AppNavHost() } } }
        composeRule.waitForIdle()
    }

    private fun signInFromAjustes() {
        composeRule.openAjustes()
        composeRule.onNode(hasText("Copia en la nube") and hasClickAction()).performScrollTo().performClick()
        signIn()
    }

    private fun signIn() {
        composeRule.waitUntilDrawn(hasText("Entra a tu cuenta"))
        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput("ana@example.com")
        composeRule.onAllNodes(hasSetTextAction())[1].performTextInput("clave-segura-1")
        repository.answerSignIn()
        composeRule.onNode(hasText("Entrar") and hasClickAction()).performClick()
    }

    private fun movements(): List<String> = ledger().transactions.map { it.transactionId.value }

    private fun ledger(): LocalSnapshot = runBlocking { host.get<SnapshotStore>().export() }
}
