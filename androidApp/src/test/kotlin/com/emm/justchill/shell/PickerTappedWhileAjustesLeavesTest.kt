package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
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
class PickerTappedWhileAjustesLeavesTest {

    private val ledgerIo: HoldableIo = HoldableIo()
    private val documentPicker: DocumentPicker = DocumentPicker()

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(
        overrides = module {
            includes(ledgerOver(ledgerIo))
            factory<BackupAvailability> { FakeBackupAvailability(isAvailable = false) }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `the file picker tapped while a page opens never opens on the way back`() {
        val categories: SemanticsMatcher = hasText("Categorías") and hasClickAction()
        composeRule.setContent { KoinIsolatedContext(host.app) { documentPicker.Provide { AppNavHost() } } }
        composeRule.openAjustes()
        composeRule.waitUntilDrawn(categories)

        composeRule.tapInARow(
            first = categories,
            second = hasText("Traer una copia") and hasClickAction(),
            ledgerIo = ledgerIo,
            gapMillis = 16L,
        )
        composeRule.goBackTo(categories)

        assertEquals(0, documentPicker.openings)
    }
}
