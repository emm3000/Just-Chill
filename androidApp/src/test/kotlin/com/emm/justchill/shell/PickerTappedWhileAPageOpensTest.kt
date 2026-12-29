package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.preferences.AppPreferences
import com.emm.justchill.core.testing.FakeBackupAvailability
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h1600dp")
class PickerTappedWhileAPageOpensTest {

    private val ledgerIo: HoldableIo = HoldableIo()
    private val documentPicker: DocumentPicker = DocumentPicker()
    private var availability: BackupAvailability = FakeBackupAvailability(isAvailable = false)

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(
        overrides = module {
            includes(ledgerOver(ledgerIo))
            factory<BackupAvailability> { availability }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val bringACopy: SemanticsMatcher = hasText("Traer una copia") and hasClickAction()

    @Test
    fun `the files of Ajustes tapped while a page opens never open on the way back`() {
        openApp()
        composeRule.openAjustes()

        assertNoPickerOpens(openingPage = hasText("Categorías") and hasClickAction(), openingPicker = bringACopy)
    }

    @Test
    fun `the files of an empty Inicio tapped while a page opens never open on the way back`() {
        openApp()

        assertNoPickerOpens(
            openingPage = hasContentDescription("Buscar") and !hasSetTextAction(),
            openingPicker = bringACopy,
        )
    }

    @Test
    fun `the files of the page of origins tapped while a page opens never open on the way back`() {
        availability = FakeBackupAvailability(isAvailable = true)
        openApp()
        composeRule.openAjustes()
        composeRule.tapOnceDrawn(bringACopy)

        assertNoPickerOpens(
            openingPage = hasText("Desde tu cuenta") and hasClickAction(),
            openingPicker = hasText("Desde un archivo") and hasClickAction(),
        )
    }

    @Test
    fun `the files of the welcome page tapped while the first spend opens never open`() {
        host.get<AppPreferences>().firstLaunchSeen = false
        openApp()

        composeRule.tapInARow(
            first = hasText("Anotar mi primer gasto") and hasClickAction(),
            second = hasText("Ya tengo una copia") and hasClickAction(),
            ledgerIo = ledgerIo,
            wayBack = "Cerrar",
            gapMillis = 16L,
        )
        composeRule.goBackTo(bringACopy, wayBack = "Cerrar")

        assertEquals(0, documentPicker.openings)
    }

    private fun assertNoPickerOpens(openingPage: SemanticsMatcher, openingPicker: SemanticsMatcher) {
        composeRule.waitUntilDrawn(openingPage)
        composeRule.waitUntilDrawn(openingPicker)

        composeRule.tapInARow(openingPage, openingPicker, ledgerIo, gapMillis = 16L)
        composeRule.goBackTo(openingPage)

        assertEquals(0, documentPicker.openings)
    }

    private fun openApp() {
        composeRule.setContent { KoinIsolatedContext(host.app) { documentPicker.Provide { AppNavHost() } } }
    }
}
