package com.emm.justchill.shell

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.testing.FakeBackupAvailability
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import org.robolectric.annotation.Config

@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h1600dp")
class SheetTappedWhileAjustesLeavesTest(private val page: String) {

    private val ledgerIo: HoldableIo = HoldableIo()

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(
        overrides = module {
            includes(ledgerOver(ledgerIo))
            factory<BackupAvailability> { FakeBackupAvailability(isAvailable = true) }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val themes: SemanticsMatcher = row("Tema")

    @Before
    fun openAjustes() {
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.openAjustes()
        composeRule.waitUntilDrawn(row(page))
    }

    @Test
    fun `the themes tapped while a page opens are closed on the way back`() {
        composeRule.assertNoSheetIsLeftOpen(row(page), themes, ledgerIo)
    }

    @Test
    fun `the files to save tapped while a page opens are closed on the way back`() {
        composeRule.assertNoSheetIsLeftOpen(row(page), row("Guardar en un archivo"), ledgerIo)
    }

    @Test
    fun `a page tapped while the themes open never opens`() {
        val spot: Offset = composeRule.spotOn(row(page))
        composeRule.mainClock.autoAdvance = false
        composeRule.onNode(themes).performClick()
        composeRule.letTheHostWorkFor(16L)
        composeRule.tapTheWindowOnTop(spot)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        composeRule.onNode(themes).assertIsDisplayed()
    }

    private fun row(title: String): SemanticsMatcher = hasText(title) and hasClickAction()

    companion object {

        @JvmStatic
        @Parameters(name = "{0}")
        fun pages(): List<String> = listOf(
            "Límite del mes",
            "Categorías",
            "Con qué pagas",
            "Copia en la nube",
            "Traer una copia",
            "Privacidad",
        )
    }
}
